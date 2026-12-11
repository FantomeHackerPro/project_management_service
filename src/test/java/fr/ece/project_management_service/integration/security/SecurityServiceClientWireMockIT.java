package fr.ece.project_management_service.integration.security;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.jayway.jsonpath.JsonPath;
import fr.ece.project_management_service.organisation.repository.OrganizationRepository;
import fr.ece.project_management_service.support.AbstractPostgresIT;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Tests d'intégration du client Security réel contre un <strong>serveur HTTP simulé
 * (WireMock)</strong> (PROMPT §6, SEC-INT-NF-006) : contrairement aux tests unitaires fondés sur
 * {@code MockRestServiceServer}, l'appel sortant traverse réellement la pile HTTP jusqu'à un socket
 * TCP, dans la chaîne complète contrôleur → garde métier → {@code AuthorizationService} → {@code
 * RestSecurityServiceClient}.
 *
 * <p>Couverture : IT-001 (ALLOW, opération exécutée), IT-002 (DENY, aucune mutation), IT-005
 * (Security indisponible), IT-006 (timeout), IT-007 ({@code actorId} issu du sujet validé, jamais
 * d'une entrée cliente), IT-008 (portée {@code PROJECT} cohérente construite depuis les faits
 * métier), IT-010 (aucun cache permissif), IT-011 (JSON invalide) et IT-012 (corrélation + en-tête
 * {@code Authorization} transmis à l'identique).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(SecurityServiceClientWireMockIT.StubJwtDecoderConfig.class)
class SecurityServiceClientWireMockIT extends AbstractPostgresIT {

  private static final String DECISION_PATH = "/api/v1/authorization/decisions";
  private static final String CORRELATION_HEADER = "X-Correlation-Id";

  private static final WireMockServer WIREMOCK =
      new WireMockServer(WireMockConfiguration.options().dynamicPort());

  static {
    WIREMOCK.start();
  }

  @DynamicPropertySource
  static void securityClientProperties(DynamicPropertyRegistry registry) {
    // Bascule le seul client Security en mode réel, pointé sur WireMock ; Identity reste en stub
    // (statut ACTIVE du profil de test) pour isoler le maillon « décision Security ».
    registry.add("app.integration.security.mode", () -> "rest");
    registry.add("app.integration.security.base-url", WIREMOCK::baseUrl);
    // Résilience déterministe : aucune nouvelle tentative, circuit jamais ouvert, délai de lecture
    // court pour éprouver le timeout.
    registry.add("app.integration.resilience.max-attempts", () -> "1");
    registry.add("app.integration.resilience.failure-rate-threshold", () -> "100");
    registry.add("app.integration.resilience.sliding-window-size", () -> "100");
    registry.add("app.integration.resilience.open-state-duration", () -> "1ms");
    registry.add("app.integration.resilience.connect-timeout", () -> "200ms");
    registry.add("app.integration.resilience.read-timeout", () -> "400ms");
  }

  @AfterAll
  static void stopWireMock() {
    WIREMOCK.stop();
  }

  @Autowired private MockMvc mockMvc;
  @Autowired private OrganizationRepository organizationRepository;

  @BeforeEach
  void resetStubs() {
    WIREMOCK.resetAll();
  }

  @Test
  void allowsAndTransmitsUserTokenAndCorrelationIdOverRealHttp() throws Exception {
    stubDecision(200, "{\"decision\":\"ALLOW\",\"decisionId\":\"dec-1\",\"reasonCode\":\"OK\"}");
    long before = organizationRepository.count();

    mockMvc
        .perform(
            post("/api/v1/organizations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice")
                .header(CORRELATION_HEADER, "corr-it012abcd")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Org-" + UUID.randomUUID() + "\"}"))
        .andExpect(status().isCreated());

    // IT-001 : la décision ALLOW reçue réellement par HTTP laisse l'opération s'exécuter.
    assertThat(organizationRepository.count()).isEqualTo(before + 1);

    // IT-012 / SEC-INT-F-002 : JWT utilisateur et corrélation transmis tels quels au contrat PRD
    // §6.
    WIREMOCK.verify(
        postRequestedFor(urlEqualTo(DECISION_PATH))
            .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Bearer alice"))
            .withHeader(CORRELATION_HEADER, equalTo("corr-it012abcd"))
            .withRequestBody(matchingJsonPath("$.actorId", equalTo("alice")))
            .withRequestBody(matchingJsonPath("$.action", equalTo("organization.create")))
            .withRequestBody(matchingJsonPath("$.scopeType", equalTo("PLATFORM"))));
  }

  @Test
  void deniesWithoutSideEffectWhenSecurityDenies() throws Exception {
    stubDecision(200, "{\"decision\":\"DENY\"}");
    long before = organizationRepository.count();

    createOrganization("alice")
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));

    assertThat(organizationRepository.count()).isEqualTo(before);
  }

  @Test
  void failsClosedWithoutSideEffectWhenSecurityIsUnavailable() throws Exception {
    long before = organizationRepository.count();

    for (int status : new int[] {503, 429, 500}) {
      stubDecision(status, "{}");
      createOrganization("alice")
          .andExpect(status().isServiceUnavailable())
          .andExpect(jsonPath("$.code").value("DEPENDENCY_UNAVAILABLE"));
    }

    assertThat(organizationRepository.count()).isEqualTo(before);
  }

  @Test
  void failsClosedWithoutSideEffectWhenSecurityTimesOut() throws Exception {
    long before = organizationRepository.count();
    WIREMOCK.stubFor(
        WireMock.post(urlEqualTo(DECISION_PATH))
            .willReturn(
                aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withFixedDelay(1500)
                    // Même une réponse ALLOW tardive ne doit jamais autoriser l'opération.
                    .withBody("{\"decision\":\"ALLOW\"}")));

    createOrganization("alice")
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("DEPENDENCY_UNAVAILABLE"));

    assertThat(organizationRepository.count()).isEqualTo(before);
  }

  @Test
  void failsClosedWhenSecurityResponseIsNotValidJson() throws Exception {
    stubDecision(200, "not-json");

    createOrganization("alice")
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("DEPENDENCY_UNAVAILABLE"));
  }

  @Test
  void doesNotCacheDecisionBetweenConsecutiveCalls() throws Exception {
    stubDecision(200, "{\"decision\":\"ALLOW\"}");
    createOrganization("alice").andExpect(status().isCreated());

    // Un rôle est révoqué : la décision suivante doit la refléter (aucun cache permissif,
    // SEC-INT-NF-001 / OPEN-07).
    WIREMOCK.resetAll();
    stubDecision(200, "{\"decision\":\"DENY\"}");
    createOrganization("alice").andExpect(status().isForbidden());

    WIREMOCK.verify(1, postRequestedFor(urlEqualTo(DECISION_PATH)));
  }

  /**
   * IT-007 : l'{@code actorId} transmis provient exclusivement du sujet du JWT validé — aucune
   * valeur d'origine cliente (en-têtes forgés « frontend ») ne peut l'influencer (SEC-INT-F-004).
   */
  @Test
  void neverDerivesActorIdFromClientSuppliedInput() throws Exception {
    stubDecision(200, "{\"decision\":\"ALLOW\"}");

    mockMvc
        .perform(
            post("/api/v1/organizations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice")
                .header("X-Actor-Id", "mallory")
                .header("X-User-Id", "mallory")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Org-" + UUID.randomUUID() + "\"}"))
        .andExpect(status().isCreated());

    WIREMOCK.verify(
        postRequestedFor(urlEqualTo(DECISION_PATH))
            .withRequestBody(matchingJsonPath("$.actorId", equalTo("alice")))
            .withoutHeader("X-Actor-Id")
            .withoutHeader("X-User-Id"));
  }

  /**
   * IT-008 : la portée est construite depuis les <strong>faits métier</strong> du PMS, jamais
   * depuis le frontend (SEC-INT-F-005 / PRD §9). Sur une opération projet, la demande transmise
   * porte une portée {@code PROJECT} cohérente ({@code scopeId} = identifiant serveur du projet).
   * La portée <em>incohérente</em> est par construction impossible : elle est rejetée dès
   * l'instanciation du DTO (cf. {@code AuthorizationDecisionRequestTest}).
   */
  @Test
  void buildsCoherentProjectScopeFromServerFacts() throws Exception {
    stubDecision(200, "{\"decision\":\"ALLOW\"}");
    String organizationId = createOrganizationId("alice");
    String projectId = createProjectId("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/archive", projectId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer alice"))
        .andExpect(status().isOk());

    WIREMOCK.verify(
        postRequestedFor(urlEqualTo(DECISION_PATH))
            .withRequestBody(matchingJsonPath("$.scopeType", equalTo("PROJECT")))
            .withRequestBody(matchingJsonPath("$.scopeId", equalTo(projectId))));
  }

  private String createOrganizationId(String actor) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/organizations")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Org-" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private String createProjectId(String actor, String organizationId) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"organizationId\":\""
                            + organizationId
                            + "\",\"name\":\"Projet-"
                            + UUID.randomUUID()
                            + "\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private ResultActions createOrganization(String actor) throws Exception {
    return mockMvc.perform(
        post("/api/v1/organizations")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + actor)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Org-" + UUID.randomUUID() + "\"}"));
  }

  private static void stubDecision(int status, String body) {
    WIREMOCK.stubFor(
        WireMock.post(urlEqualTo(DECISION_PATH))
            .willReturn(
                aResponse()
                    .withStatus(status)
                    .withHeader("Content-Type", "application/json")
                    .withBody(body)));
  }

  /**
   * Décodeur JWT de test : le sujet porte la valeur du jeton (nom d'acteur), comme les IT
   * existants.
   */
  @TestConfiguration
  static class StubJwtDecoderConfig {

    @Bean
    @Primary
    JwtDecoder stubJwtDecoder() {
      return token ->
          Jwt.withTokenValue(token)
              .header("alg", "none")
              .subject(token)
              .issuedAt(Instant.now())
              .expiresAt(Instant.now().plusSeconds(300))
              .build();
    }
  }
}
