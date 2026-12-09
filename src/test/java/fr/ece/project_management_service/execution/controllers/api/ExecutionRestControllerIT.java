package fr.ece.project_management_service.execution.controllers.api;

import static org.hamcrest.Matchers.contains;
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
 * Intégration HTTP du module {@code execution} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet, 404 cloisonné) et les règles
 * clés : transitions d'état contrôlées (PMS-EXEC-001), données réelles distinctes des planifiées
 * (PMS-EXEC-002), avancement parent hybride (PMS-EXEC-003) et écarts dates/durée (PMS-EXEC-005).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ExecutionRestControllerIT.StubJwtDecoderConfig.class)
class ExecutionRestControllerIT extends AbstractPostgresIT {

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

  private String createWorkItem(
      String actor,
      String projectId,
      String name,
      String parentId,
      String duration,
      String plannedStart,
      String plannedEnd)
      throws Exception {
    StringBuilder json =
        new StringBuilder("{\"type\":\"TASK\",\"name\":\"").append(name).append("\"");
    if (parentId != null) {
      json.append(",\"parentId\":\"").append(parentId).append("\"");
    }
    if (duration != null) {
      json.append(",\"duration\":").append(duration);
    }
    if (plannedStart != null) {
      json.append(",\"plannedStart\":\"").append(plannedStart).append("\"");
    }
    if (plannedEnd != null) {
      json.append(",\"plannedEnd\":\"").append(plannedEnd).append("\"");
    }
    json.append("}");
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/work-items", projectId)
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json.toString()))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void createExecutionUpdate(
      String actor,
      String projectId,
      String workItemId,
      String progress,
      String executionStatus,
      String actualStart,
      String actualEnd)
      throws Exception {
    StringBuilder json = new StringBuilder("{\"workItemId\":\"").append(workItemId).append("\"");
    json.append(",\"progress\":").append(progress);
    json.append(",\"status\":\"").append(executionStatus).append("\"");
    if (actualStart != null) {
      json.append(",\"actualStart\":\"").append(actualStart).append("\"");
    }
    if (actualEnd != null) {
      json.append(",\"actualEnd\":\"").append(actualEnd).append("\"");
    }
    json.append("}");
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/execution-updates", projectId)
                .header(AUTH, "Bearer " + actor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.toString()))
        .andExpect(status().isCreated());
  }

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/execution-updates", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\""
                        + UUID.randomUUID()
                        + "\",\"progress\":10,\"status\":\"IN_PROGRESS\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createExecutionUpdateReturns201() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "Tâche", null, "8", null, null);

    createExecutionUpdate("alice", projectId, workItemId, "50.00", "IN_PROGRESS", null, null);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/execution-updates", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)))
        .andExpect(jsonPath("$.content[0].status").value("IN_PROGRESS"))
        .andExpect(jsonPath("$.content[0].authorUserId").value("alice"));
  }

  @Test
  void invalidTransitionReturns422() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "Tâche", null, "8", null, null);

    // Interdiction de passer directement à DONE sans être passé par IN_PROGRESS (PMS-EXEC-001).
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/execution-updates", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\"" + workItemId + "\",\"progress\":100,\"status\":\"DONE\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void parentProgressIsComputedFromChildren() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String parentId = createWorkItem("alice", projectId, "Lot", null, null, null, null);
    String shortChild = createWorkItem("alice", projectId, "Court", parentId, "1", null, null);
    String longChild = createWorkItem("alice", projectId, "Long", parentId, "3", null, null);

    createExecutionUpdate("alice", projectId, shortChild, "100.00", "IN_PROGRESS", null, null);
    createExecutionUpdate("alice", projectId, longChild, "0.00", "IN_PROGRESS", null, null);

    mockMvc
        .perform(get("/api/v1/projects/{id}/progress", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.workItemId == '" + parentId + "')].progress", contains(25.0)));
  }

  @Test
  void variancesComputeDateAndDurationGaps() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId =
        createWorkItem(
            "alice", projectId, "Tâche", null, "8", "2026-06-01T00:00:00Z", "2026-06-11T00:00:00Z");

    createExecutionUpdate(
        "alice",
        projectId,
        workItemId,
        "80.00",
        "IN_PROGRESS",
        "2026-06-03T00:00:00Z",
        "2026-06-15T00:00:00Z");

    mockMvc
        .perform(get("/api/v1/projects/{id}/variances", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.workItemId == '" + workItemId + "')].startVarianceDays", contains(2)))
        .andExpect(
            jsonPath("$[?(@.workItemId == '" + workItemId + "')].endVarianceDays", contains(4)))
        .andExpect(
            jsonPath(
                "$[?(@.workItemId == '" + workItemId + "')].durationVarianceDays", contains(2)));
  }

  @Test
  void executionUpdateForForeignWorkItemReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/execution-updates", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\""
                        + UUID.randomUUID()
                        + "\",\"progress\":10,\"status\":\"IN_PROGRESS\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void executionUpdateInForeignProjectIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "Tâche", null, "8", null, null);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/execution-updates", projectId)
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\""
                        + workItemId
                        + "\",\"progress\":10,\"status\":\"IN_PROGRESS\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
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
