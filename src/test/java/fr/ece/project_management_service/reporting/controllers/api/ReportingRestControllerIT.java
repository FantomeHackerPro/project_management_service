package fr.ece.project_management_service.reporting.controllers.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
 * Intégration HTTP du module {@code reporting} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet) et les règles clés :
 * indicateurs scopés (PMS-REP-001), vues planifié/réel filtrables sans contournement
 * (PMS-REP-002/003), export CSV/JSON (PMS-REP-004) et partage externe désactivé par défaut
 * (PMS-REP-005).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReportingRestControllerIT.StubJwtDecoderConfig.class)
class ReportingRestControllerIT extends AbstractPostgresIT {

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
      String actor, String projectId, String name, String plannedStart, String plannedEnd)
      throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/work-items", projectId)
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"type\":\"TASK\",\"name\":\""
                            + name
                            + "\",\"duration\":8,\"plannedStart\":\""
                            + plannedStart
                            + "\",\"plannedEnd\":\""
                            + plannedEnd
                            + "\"}"))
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
      String status,
      String actualStart,
      String actualEnd)
      throws Exception {
    StringBuilder json = new StringBuilder();
    json.append("{\"workItemId\":\"")
        .append(workItemId)
        .append("\",\"progress\":")
        .append(progress);
    json.append(",\"status\":\"").append(status).append("\"");
    // Les dates réelles sont optionnelles : on omet les champs plutôt que d'envoyer la chaîne
    // "null", illisible pour la désérialisation des Instant.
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

  private String scenarioProject(String actor) throws Exception {
    String organizationId = createOrganization(actor);
    return createProject(actor, organizationId);
  }

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(get("/api/v1/projects/{id}/reports", UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void dashboardReturnsScopedIndicators() throws Exception {
    String projectId = scenarioProject("alice");
    String workItemId =
        createWorkItem("alice", projectId, "Tâche", "2026-06-01T00:00:00Z", "2026-06-10T00:00:00Z");
    createExecutionUpdate(
        "alice",
        projectId,
        workItemId,
        "80.00",
        "IN_PROGRESS",
        "2026-06-03T00:00:00Z",
        "2026-06-15T00:00:00Z");

    mockMvc
        .perform(get("/api/v1/projects/{id}/reports", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.projectId").value(projectId))
        .andExpect(jsonPath("$.totalWorkItems").value(1))
        .andExpect(jsonPath("$.startedWorkItems").value(1))
        .andExpect(jsonPath("$.lateWorkItems").value(1))
        .andExpect(jsonPath("$.workItemsByStatus.TODO").value(1));
  }

  @Test
  void scheduleViewCombinesPlannedAndActualAndFilters() throws Exception {
    String projectId = scenarioProject("alice");
    String workItemId =
        createWorkItem("alice", projectId, "Tâche", "2026-06-01T00:00:00Z", "2026-06-10T00:00:00Z");
    createExecutionUpdate(
        "alice",
        projectId,
        workItemId,
        "80.00",
        "IN_PROGRESS",
        "2026-06-03T00:00:00Z",
        "2026-06-15T00:00:00Z");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/schedule", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRows").value(1))
        .andExpect(jsonPath("$.rows[0].workItemId").value(workItemId))
        .andExpect(jsonPath("$.rows[0].actualEnd").isNotEmpty())
        .andExpect(jsonPath("$.rows[0].endVarianceDays").value(5));

    // Filtre par type : ne contourne pas le périmètre, ne fait que restreindre.
    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/schedule", projectId)
                .param("type", "MILESTONE")
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRows").value(0));
  }

  @Test
  void progressViewReturnsEffectiveProgress() throws Exception {
    String projectId = scenarioProject("alice");
    String workItemId =
        createWorkItem("alice", projectId, "Tâche", "2026-06-01T00:00:00Z", "2026-06-10T00:00:00Z");
    createExecutionUpdate("alice", projectId, workItemId, "80.00", "IN_PROGRESS", null, null);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/progress", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.workItemId == '" + workItemId + "')].progress")
                .value(org.hamcrest.Matchers.contains(80.0)));
  }

  @Test
  void reportOnForeignProjectIsForbiddenWith403() throws Exception {
    String projectId = scenarioProject("alice");

    mockMvc
        .perform(get("/api/v1/projects/{id}/reports", projectId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void exportDefaultsToCsv() throws Exception {
    String projectId = scenarioProject("alice");
    createWorkItem("alice", projectId, "Tâche", "2026-06-01T00:00:00Z", "2026-06-10T00:00:00Z");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/export", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith("text/csv"))
        .andExpect(header().string("Content-Disposition", containsString("schedule-")))
        .andExpect(content().string(containsString("workItemId,name,type,status")));
  }

  @Test
  void exportJsonWhenRequested() throws Exception {
    String projectId = scenarioProject("alice");
    createWorkItem("alice", projectId, "Tâche", "2026-06-01T00:00:00Z", "2026-06-10T00:00:00Z");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/export", projectId)
                .param("format", "json")
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().string(containsString("\"workItemId\"")));
  }

  @Test
  void exportRejectsUnsupportedFormatWith422() throws Exception {
    String projectId = scenarioProject("alice");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/export", projectId)
                .param("format", "xml")
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void externalSharingIsDisabledByDefault() throws Exception {
    String projectId = scenarioProject("alice");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/reports/export", projectId)
                .param("share", "true")
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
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
