package fr.ece.project_management_service.finance.controllers.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.ece.project_management_service.support.AbstractPostgresIT;
import java.time.Instant;
import java.util.UUID;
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
import org.springframework.test.web.servlet.MockMvc;

/**
 * Intégration HTTP du module {@code finance} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet, 404 cloisonné) et les règles
 * clés : budgets multiples par projet (PMS-FIN-001), enregistrement de coûts planifiés/réalisés
 * (PMS-FIN-002/003) et calcul de l'écart prévu/réalisé (PMS-FIN-004).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FinanceRestControllerIT.StubJwtDecoderConfig.class)
class FinanceRestControllerIT extends AbstractPostgresIT {

  private static final String AUTH = HttpHeaders.AUTHORIZATION;

  @Autowired private MockMvc mockMvc;

  private String createOrganization(String actor) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/organizations")
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Org-" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private String createProject(String actor, String organizationId) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects")
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"organizationId\":\"" + organizationId + "\",\"name\":\"P\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void createBudget(
      String actor,
      String projectId,
      String type,
      String amount,
      String periodStart,
      String periodEnd)
      throws Exception {
    String periods =
        (periodStart == null ? "" : ",\"periodStart\":\"" + periodStart + "\"")
            + (periodEnd == null ? "" : ",\"periodEnd\":\"" + periodEnd + "\"");
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/budgets", projectId)
                .header(AUTH, "Bearer " + actor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"type\":\""
                        + type
                        + "\",\"currency\":\"EUR\",\"amount\":"
                        + amount
                        + periods
                        + "}"))
        .andExpect(status().isCreated());
  }

  private void createCost(String actor, String projectId, String amount, boolean planned)
      throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/costs", projectId)
                .header(AUTH, "Bearer " + actor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"category\":\"LABOR\",\"amount\":"
                        + amount
                        + ",\"planned\":"
                        + planned
                        + ",\"recordDate\":\"2026-06-01\",\"currency\":\"EUR\"}"))
        .andExpect(status().isCreated());
  }

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/budgets", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"INITIAL\",\"currency\":\"EUR\",\"amount\":10}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createBudgetReturns201AndAllowsMultipleBudgets() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    createBudget("alice", projectId, "INITIAL", "1000.00", null, null);
    createBudget("alice", projectId, "CONTINGENCY", "250.00", null, null);

    mockMvc
        .perform(get("/api/v1/projects/{id}/budgets", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(2)))
        .andExpect(jsonPath("$.content[0].currency").value("EUR"));
  }

  @Test
  void budgetWithEndBeforeStartReturns422() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/budgets", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"type\":\"INITIAL\",\"currency\":\"EUR\",\"amount\":100,"
                        + "\"periodStart\":\"2026-06-10\",\"periodEnd\":\"2026-06-01\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void createCostReturns201() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/costs", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"category\":\"MATERIAL\",\"amount\":400.00,\"planned\":false,"
                        + "\"recordDate\":\"2026-06-01\",\"currency\":\"eur\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.category").value("MATERIAL"))
        .andExpect(jsonPath("$.currency").value("EUR"))
        .andExpect(jsonPath("$.planned").value(false));
  }

  @Test
  void budgetVsActualComputesVariance() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    createBudget("alice", projectId, "INITIAL", "1000.00", null, null);
    createCost("alice", projectId, "400.00", false);
    createCost("alice", projectId, "100.00", true);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/budget-vs-actual", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
        .andExpect(jsonPath("$[0].currency").value("EUR"))
        .andExpect(jsonPath("$[0].budgetTotal").value(1000))
        .andExpect(jsonPath("$[0].plannedCostTotal").value(100))
        .andExpect(jsonPath("$[0].actualCostTotal").value(400))
        .andExpect(jsonPath("$[0].variance").value(600));
  }

  @Test
  void costWithForeignWorkItemReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/costs", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\""
                        + UUID.randomUUID()
                        + "\",\"category\":\"LABOR\",\"amount\":10.00,\"planned\":false,"
                        + "\"recordDate\":\"2026-06-01\",\"currency\":\"EUR\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void budgetInForeignProjectIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/budgets", projectId)
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"INITIAL\",\"currency\":\"EUR\",\"amount\":10.00}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownBudgetReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/budgets/{bid}", projectId, UUID.randomUUID())
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  /** Décodeur JWT de test : le sujet porte la valeur du jeton (nom d'acteur). */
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
