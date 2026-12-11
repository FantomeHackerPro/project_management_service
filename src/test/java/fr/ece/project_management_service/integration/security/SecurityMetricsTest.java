package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.ece.project_management_service.common.exception.AuthorizationUnavailableException;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.config.IntegrationProperties;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.micrometer.core.instrument.distribution.HistogramSnapshot;
import io.micrometer.core.instrument.distribution.ValueAtPercentile;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Métriques Micrometer des appels de décision (SEC-INT-NF-002 / NF-008) : comptage par issue
 * (ALLOW/DENY/UNAVAILABLE), distinction des expirations de délai, et exposition de la latence en
 * p50/p95/p99 (percentiles déclarés par {@code management.metrics.distribution.percentiles} et
 * exposés via Actuator).
 */
class SecurityMetricsTest {

  private static final String DECISION_URL =
      "https://security.local/api/v1/authorization/decisions";

  private MockRestServiceServer server;
  private RestClient.Builder builder;
  private SimpleMeterRegistry meterRegistry;
  private RestSecurityServiceClient client;

  @BeforeEach
  void setUp() {
    builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    meterRegistry = new SimpleMeterRegistry();
    meterRegistry.config().meterFilter(percentileFilter());
    client =
        new RestSecurityServiceClient(
            builder.build(),
            () -> "user-jwt",
            DECISION_URL,
            "X-Correlation-Id",
            ResilienceExecutor.from(
                "test-metrics",
                new IntegrationProperties.Resilience(
                    1,
                    Duration.ofMillis(1),
                    50f,
                    100,
                    Duration.ofSeconds(1),
                    Duration.ofSeconds(1),
                    Duration.ofSeconds(1))),
            meterRegistry);
  }

  /** Filtre appliqué comme en production : percentiles p50/p95/p99 sur la métrique de décision. */
  private static MeterFilter percentileFilter() {
    return new MeterFilter() {
      @Override
      public DistributionStatisticConfig configure(
          Meter.Id id, DistributionStatisticConfig config) {
        if (!id.getName().equals(RestSecurityServiceClient.DECISION_METRIC)) {
          return config;
        }
        return DistributionStatisticConfig.builder()
            .percentiles(0.5, 0.95, 0.99)
            .build()
            .merge(config);
      }
    };
  }

  private static AuthorizationDecisionRequest request() {
    return new AuthorizationDecisionRequest(
        "asp-uuid-1",
        "organization.update",
        "ORGANIZATION",
        "org-1",
        ScopeType.ORGANIZATION,
        "org-1",
        Map.of());
  }

  private double count(String outcome, String error) {
    Timer timer =
        meterRegistry
            .find(RestSecurityServiceClient.DECISION_METRIC)
            .tag("outcome", outcome)
            .tag("error", error)
            .timer();
    return timer == null ? 0.0 : timer.count();
  }

  @Test
  void countsAllowAndDenyDecisionsSeparately() {
    server
        .expect(requestTo(DECISION_URL))
        .andRespond(withSuccess("{\"decision\":\"ALLOW\"}", MediaType.APPLICATION_JSON));

    assertThat(client.decide(request())).isEqualTo(Decision.ALLOW);
    assertThat(count("ALLOW", "NONE")).isEqualTo(1.0);
    assertThat(count("DENY", "NONE")).isZero();

    server.reset();
    server
        .expect(requestTo(DECISION_URL))
        .andRespond(withSuccess("{\"decision\":\"DENY\"}", MediaType.APPLICATION_JSON));

    assertThat(client.decide(request())).isEqualTo(Decision.DENY);
    assertThat(count("DENY", "NONE")).isEqualTo(1.0);
  }

  @Test
  void countsServerErrorAsUnavailableAndNeverAsAllow() {
    server.expect(requestTo(DECISION_URL)).andRespond(withServerError());

    assertThatThrownBy(() -> client.decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);

    assertThat(count("UNAVAILABLE", "OTHER")).isEqualTo(1.0);
    assertThat(count("ALLOW", "NONE")).isZero();
  }

  @Test
  void distinguishesTimeoutsFromOtherUnavailability() {
    server
        .expect(requestTo(DECISION_URL))
        .andRespond(withException(new SocketTimeoutException("read timed out")));

    assertThatThrownBy(() -> client.decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);

    assertThat(count("UNAVAILABLE", "TIMEOUT")).isEqualTo(1.0);
    assertThat(count("UNAVAILABLE", "OTHER")).isZero();
  }

  @Test
  void exposesDecisionLatencyAsPercentiles() {
    server
        .expect(requestTo(DECISION_URL))
        .andRespond(withSuccess("{\"decision\":\"ALLOW\"}", MediaType.APPLICATION_JSON));

    client.decide(request());

    HistogramSnapshot snapshot =
        meterRegistry
            .get(RestSecurityServiceClient.DECISION_METRIC)
            .tag("outcome", "ALLOW")
            .tag("error", "NONE")
            .timer()
            .takeSnapshot();

    assertThat(snapshot.count()).isEqualTo(1L);
    assertThat(snapshot.percentileValues())
        .extracting(ValueAtPercentile::percentile)
        .containsExactly(0.5, 0.95, 0.99);
  }
}
