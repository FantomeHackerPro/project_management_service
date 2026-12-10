package fr.ece.project_management_service.integration.identity;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Client Identity réel : résolution de profil et statut UNKNOWN en cas d'indisponibilité (KCB-009).
 */
class RestIdentityClientTest {

  private static final String PROFILE_PATH = "https://identity.local/api/v1/users/{userId}";
  private static final String USER_URL = "https://identity.local/api/v1/users/u-1";
  private static final String CORRELATION_HEADER = "X-Correlation-Id";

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

  private RestIdentityClient client() {
    return new RestIdentityClient(
        builder.build(), () -> "service-token", PROFILE_PATH, CORRELATION_HEADER, resilience);
  }

  @Test
  void returnsResolvedProfile() {
    server
        .expect(requestTo(USER_URL))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer service-token"))
        .andRespond(
            withSuccess(
                "{\"userId\":\"u-1\",\"userIdentityId\":\"asp-1\",\"status\":\"ACTIVE\","
                    + "\"displayName\":\"Alice\"}",
                MediaType.APPLICATION_JSON));

    IdentityProfile profile = client().resolve("u-1");

    assertThat(profile.userId()).isEqualTo("u-1");
    assertThat(profile.userIdentityId()).isEqualTo("asp-1");
    assertThat(profile.status()).isEqualTo(AspenAccountStatus.ACTIVE);
    server.verify();
  }

  @Test
  void leavesBusinessIdentityNullWhenContractDoesNotProvideIt() {
    server
        .expect(requestTo(USER_URL))
        .andRespond(
            withSuccess("{\"userId\":\"u-1\",\"status\":\"ACTIVE\"}", MediaType.APPLICATION_JSON));

    IdentityProfile profile = client().resolve("u-1");

    assertThat(profile.userId()).isEqualTo("u-1");
    assertThat(profile.userIdentityId()).isNull();
    assertThat(profile.status()).isEqualTo(AspenAccountStatus.ACTIVE);
  }

  @Test
  void propagatesCorrelationIdHeader() {
    MDC.put(CorrelationId.MDC_KEY, "corr-abc-123");
    try {
      server
          .expect(requestTo(USER_URL))
          .andExpect(header(CORRELATION_HEADER, "corr-abc-123"))
          .andRespond(
              withSuccess(
                  "{\"userId\":\"u-1\",\"status\":\"ACTIVE\"}", MediaType.APPLICATION_JSON));

      assertThat(client().resolve("u-1").status()).isEqualTo(AspenAccountStatus.ACTIVE);
      server.verify();
    } finally {
      MDC.remove(CorrelationId.MDC_KEY);
    }
  }

  @Test
  void reportsAccessWhenAccountIsActive() {
    server
        .expect(requestTo(USER_URL))
        .andRespond(
            withSuccess("{\"userId\":\"u-1\",\"status\":\"ACTIVE\"}", MediaType.APPLICATION_JSON));

    assertThat(client().isActive("u-1")).isTrue();
  }

  @Test
  void returnsUnknownWhenResponseIsMissingUserId() {
    server
        .expect(requestTo(USER_URL))
        .andRespond(withSuccess("{\"status\":\"ACTIVE\"}", MediaType.APPLICATION_JSON));

    assertThat(client().resolve("u-1").status()).isEqualTo(AspenAccountStatus.UNKNOWN);
  }

  @Test
  void returnsUnknownWhenServiceIsUnavailable() {
    server.expect(requestTo(USER_URL)).andRespond(withServerError());

    IdentityProfile profile = client().resolve("u-1");

    assertThat(profile.userId()).isEqualTo("u-1");
    assertThat(profile.status()).isEqualTo(AspenAccountStatus.UNKNOWN);
  }
}
