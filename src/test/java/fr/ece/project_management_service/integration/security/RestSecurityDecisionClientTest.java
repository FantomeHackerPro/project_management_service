package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.integration.config.IntegrationProperties;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Client Security réel : appel REST authentifié et refus sécurisé (fail closed, SEC-018/019). */
class RestSecurityDecisionClientTest {

  private static final String DECISION_URL = "https://security.local/api/v1/decisions";
  private static final String CORRELATION_HEADER = "X-Correlation-Id";

  private static final SecurityDecisionRequest REQUEST =
      new SecurityDecisionRequest(
          "actor", "project.read", "project", "p1", null, null, Map.of("k", "v"));

  private RestClient.Builder builder;
  private MockRestServiceServer server;
  private ResilienceExecutor resilience;

  @BeforeEach
  void setUp() {
    builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    resilience =
        ResilienceExecutor.from(
            "test",
            new IntegrationProperties.Resilience(
                1,
                Duration.ofMillis(1),
                50f,
                100,
                Duration.ofSeconds(1),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1)));
  }

  private RestSecurityDecisionClient client() {
    return new RestSecurityDecisionClient(
        builder.build(), () -> "service-token", DECISION_URL, CORRELATION_HEADER, resilience);
  }

  @Test
  void returnsAllowWhenServiceGrantsAccess() {
    server
        .expect(requestTo(DECISION_URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer service-token"))
        .andRespond(withSuccess("{\"decision\":\"ALLOW\"}", MediaType.APPLICATION_JSON));

    assertThat(client().decide(REQUEST)).isEqualTo(SecurityDecision.ALLOW);
    server.verify();
  }

  @Test
  void propagatesCorrelationIdHeader() {
    MDC.put(CorrelationId.MDC_KEY, "corr-abc-123");
    try {
      server
          .expect(requestTo(DECISION_URL))
          .andExpect(header(CORRELATION_HEADER, "corr-abc-123"))
          .andRespond(withSuccess("{\"decision\":\"ALLOW\"}", MediaType.APPLICATION_JSON));

      assertThat(client().decide(REQUEST)).isEqualTo(SecurityDecision.ALLOW);
      server.verify();
    } finally {
      MDC.remove(CorrelationId.MDC_KEY);
    }
  }

  @Test
  void deniesWhenResponseIsUnrecognized() {
    server
        .expect(requestTo(DECISION_URL))
        .andRespond(withSuccess("{\"decision\":\"MAYBE\"}", MediaType.APPLICATION_JSON));

    assertThat(client().decide(REQUEST)).isEqualTo(SecurityDecision.DENY);
  }

  @Test
  void deniesWhenServiceIsUnavailable() {
    server.expect(requestTo(DECISION_URL)).andRespond(withServerError());

    assertThat(client().decide(REQUEST)).isEqualTo(SecurityDecision.DENY);
  }
}
