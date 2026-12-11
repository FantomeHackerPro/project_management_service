package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import fr.ece.project_management_service.common.exception.AuthorizationUnavailableException;
import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.config.IntegrationProperties;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;

/**
 * Client Security réel : contrat PRD §6 (route, corps, JWT utilisateur, corrélation) et mapping
 * complet des erreurs du PRD §11 (§200 ALLOW/DENY, décision invalide, 400, 401, 403, 404, 429, 5xx,
 * jeton absent) — SEC-INT-F-001 à F-009, NF-001.
 */
class RestSecurityServiceClientTest {

  private static final String DECISION_URL =
      "https://security.local/api/v1/authorization/decisions";
  private static final String CORRELATION_HEADER = "X-Correlation-Id";

  private MockRestServiceServer server;
  private RestClient.Builder builder;
  private ResilienceExecutor resilience;
  private SimpleMeterRegistry meterRegistry;

  @BeforeEach
  void setUp() {
    builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    meterRegistry = new SimpleMeterRegistry();
    resilience =
        ResilienceExecutor.from(
            "test-security",
            new IntegrationProperties.Resilience(
                1,
                Duration.ofMillis(1),
                50f,
                100,
                Duration.ofSeconds(1),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1)));
  }

  private RestSecurityServiceClient client(Supplier<String> accessToken) {
    return new RestSecurityServiceClient(
        builder.build(), accessToken, DECISION_URL, CORRELATION_HEADER, resilience, meterRegistry);
  }

  private static AuthorizationDecisionRequest request() {
    return new AuthorizationDecisionRequest(
        "asp-uuid-1",
        "organization.update",
        "ORGANIZATION",
        "org-1",
        ScopeType.ORGANIZATION,
        "org-1",
        Map.of("channel", "web"));
  }

  private ResponseActions expectCall() {
    return server.expect(requestTo(DECISION_URL)).andExpect(method(HttpMethod.POST));
  }

  private void expectCallReturning(HttpStatus status, String body) {
    expectCall().andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
  }

  @Test
  void sendsPrdContractWithUserTokenAndCorrelationIdThenReturnsAllow() {
    MDC.put(CorrelationId.MDC_KEY, "corr-42");
    try {
      expectCall()
          .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
          .andExpect(header(CORRELATION_HEADER, "corr-42"))
          .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
          // Le corps est exactement le schéma PRD §6.2 : aucun champ parasite (clientService).
          .andExpect(
              content()
                  .json(
                      """
                      {"actorId":"asp-uuid-1","action":"organization.update",\
                      "resourceType":"ORGANIZATION","resourceId":"org-1",\
                      "scopeType":"ORGANIZATION","scopeId":"org-1",\
                      "context":{"channel":"web"}}\
                      """))
          .andRespond(
              withSuccess(
                  """
                  {"decision":"ALLOW","decisionId":"dec-1","reasonCode":"OK",\
                  "policyVersion":null,"evaluatedAt":"2026-01-01T00:00:00Z",\
                  "correlationId":"corr-42"}\
                  """,
                  MediaType.APPLICATION_JSON));

      Decision decision = client(() -> "user-jwt").decide(request());

      assertThat(decision).isEqualTo(Decision.ALLOW);
      server.verify();
    } finally {
      MDC.remove(CorrelationId.MDC_KEY);
    }
  }

  @Test
  void returnsDenyWhenSecurityRendersAnExplicitDenyDecision() {
    expectCallReturning(HttpStatus.OK, "{\"decision\":\"DENY\"}");

    assertThat(client(() -> "user-jwt").decide(request())).isEqualTo(Decision.DENY);
  }

  @Test
  void failsClosedWhenDecisionValueIsUnknown() {
    expectCallReturning(HttpStatus.OK, "{\"decision\":\"MAYBE\"}");

    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void failsClosedWhenDecisionIsAbsentOrBodyIsEmpty() {
    expectCallReturning(HttpStatus.OK, "");

    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void failsClosedWhenResponseSchemaIsUnexpected() {
    expectCallReturning(HttpStatus.OK, "{\"unexpected\":\"shape\"}");

    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void failsClosedWhenResponseIsNotValidJson() {
    expectCallReturning(HttpStatus.OK, "not-json");

    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void failsClosedOnMalformedOrRejectedOrUnknownRequest() {
    for (HttpStatus status :
        new HttpStatus[] {
          HttpStatus.BAD_REQUEST,
          HttpStatus.UNAUTHORIZED,
          HttpStatus.FORBIDDEN,
          HttpStatus.NOT_FOUND,
          HttpStatus.CONFLICT
        }) {
      RestClient.Builder loopBuilder = RestClient.builder();
      MockRestServiceServer loopServer = MockRestServiceServer.bindTo(loopBuilder).build();
      loopServer
          .expect(requestTo(DECISION_URL))
          .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body("{}"));
      RestSecurityServiceClient loopClient =
          new RestSecurityServiceClient(
              loopBuilder.build(),
              () -> "user-jwt",
              DECISION_URL,
              CORRELATION_HEADER,
              resilience,
              meterRegistry);

      assertThatThrownBy(() -> loopClient.decide(request()))
          .as("statut %s", status)
          .isInstanceOf(AuthorizationUnavailableException.class);
    }
    server.verify();
  }

  @Test
  void failsClosedWhenTooManyRequestsOrServerErrorOrTimeout() {
    expectCallReturning(HttpStatus.TOO_MANY_REQUESTS, "{\"decision\":\"ALLOW\"}");
    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        // Aucune indisponibilité ne doit être transformée en autorisation (PRD §11).
        .isInstanceOf(AuthorizationUnavailableException.class);

    server.reset();
    expectCall().andRespond(withServerError());
    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);

    server.reset();
    expectCall().andRespond(withException(new java.io.IOException("read timed out")));
    assertThatThrownBy(() -> client(() -> "user-jwt").decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void failsClosedWhenNoUserTokenIsAvailable() {
    assertThatThrownBy(
            () ->
                client(
                        () -> {
                          throw new AccessDeniedException(
                              "Aucun jeton d'accès utilisateur disponible.");
                        })
                    .decide(request()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void neverExposesNorLogsUserTokenOnFailure() {
    String token = "secret-user-jwt-value";
    ListAppender<ILoggingEvent> appender = attachAppender();
    try {
      expectCall().andRespond(withServerError());

      AuthorizationUnavailableException failure =
          catchThrowableOfType(
              AuthorizationUnavailableException.class, () -> client(() -> token).decide(request()));

      // SEC-INT-NF-004 / IT-013 : ni l'exception (message + causes) ni les logs ne portent le
      // jeton.
      assertThat(failure).isNotNull();
      assertThat(causeChainText(failure)).doesNotContain(token);
      assertThat(appender.list).isNotEmpty();
      assertThat(appender.list)
          .allSatisfy(event -> assertThat(event.getFormattedMessage()).doesNotContain(token));
    } finally {
      detachAppender(appender);
    }
  }

  @Test
  void neverLogsUserTokenOnSuccess() {
    String token = "secret-user-jwt-value";
    ListAppender<ILoggingEvent> appender = attachAppender();
    try {
      expectCall().andRespond(withSuccess("{\"decision\":\"ALLOW\"}", MediaType.APPLICATION_JSON));

      client(() -> token).decide(request());

      assertThat(appender.list)
          .allSatisfy(event -> assertThat(event.getFormattedMessage()).doesNotContain(token));
    } finally {
      detachAppender(appender);
    }
  }

  private static ListAppender<ILoggingEvent> attachAppender() {
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    clientLogger().addAppender(appender);
    return appender;
  }

  private static void detachAppender(ListAppender<ILoggingEvent> appender) {
    clientLogger().detachAppender(appender);
  }

  private static ch.qos.logback.classic.Logger clientLogger() {
    return (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(RestSecurityServiceClient.class);
  }

  private static String causeChainText(Throwable throwable) {
    StringBuilder text = new StringBuilder();
    for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
      text.append(cause).append('\n');
    }
    return text.toString();
  }
}
