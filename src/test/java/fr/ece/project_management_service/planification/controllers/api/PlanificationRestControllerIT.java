package fr.ece.project_management_service.planification.controllers.api;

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
 * Intégration HTTP du module {@code planification} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet, 404 cloisonné) et les règles
 * clés : dépendances FS/SS/FF/SF, <strong>cycle interdit</strong> (CON-004, test négatif),
 * calendriers + exceptions, contraintes, baselines approuvables et recalcul de planification.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PlanificationRestControllerIT.StubJwtDecoderConfig.class)
class PlanificationRestControllerIT extends AbstractPostgresIT {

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

  private String createWorkItem(String actor, String projectId, String name) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/work-items", projectId)
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"TASK\",\"name\":\"" + name + "\",\"duration\":8}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + UUID.randomUUID()
                        + "\",\"successorId\":\""
                        + UUID.randomUUID()
                        + "\",\"type\":\"FS\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createDependencyPersistsTypeAndLag() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String a = createWorkItem("alice", projectId, "A");
    String b = createWorkItem("alice", projectId, "B");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + a
                        + "\",\"successorId\":\""
                        + b
                        + "\",\"type\":\"FS\",\"lag\":2}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("FS"))
        .andExpect(jsonPath("$.lag").value(2));
  }

  @Test
  void circularDependencyIsRejectedWith422() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String a = createWorkItem("alice", projectId, "A");
    String b = createWorkItem("alice", projectId, "B");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + a
                        + "\",\"successorId\":\""
                        + b
                        + "\",\"type\":\"FS\"}"))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + b
                        + "\",\"successorId\":\""
                        + a
                        + "\",\"type\":\"FS\"}"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void dependencyInForeignProjectIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String a = createWorkItem("alice", projectId, "A");
    String b = createWorkItem("alice", projectId, "B");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", projectId)
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + a
                        + "\",\"successorId\":\""
                        + b
                        + "\",\"type\":\"FS\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownDependencyReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/dependencies/{did}", projectId, UUID.randomUUID())
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void calendarWithExceptionIsPersisted() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    String calendarBody =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/calendars", projectId)
                    .header(AUTH, "Bearer alice")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"scope\":\"PROJECT\",\"timezone\":\"Europe/Paris\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.scope").value("PROJECT"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String calendarId = JsonPath.read(calendarBody, "$.id");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/calendars/{cid}/exceptions", projectId, calendarId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"periodStart\":\""
                        + Instant.parse("2026-05-01T00:00:00Z")
                        + "\",\"periodEnd\":\""
                        + Instant.parse("2026-05-02T00:00:00Z")
                        + "\",\"type\":\"HOLIDAY\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("HOLIDAY"));

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/calendars/{cid}/exceptions", projectId, calendarId)
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)));
  }

  @Test
  void constraintOnWorkItemIsPersisted() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "A");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/constraints", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"workItemId\":\""
                        + workItemId
                        + "\",\"type\":\"START_NO_EARLIER_THAN\",\"constraintDate\":\""
                        + Instant.parse("2026-06-01T09:00:00Z")
                        + "\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("START_NO_EARLIER_THAN"))
        .andExpect(jsonPath("$.workItemId").value(workItemId));
  }

  @Test
  void baselineCanBeCreatedThenApproved() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    createWorkItem("alice", projectId, "A");

    String baselineBody =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/baselines", projectId)
                    .header(AUTH, "Bearer alice")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"versionLabel\":\"v1\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.itemCount").value(1))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String baselineId = JsonPath.read(baselineBody, "$.id");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/baselines/{bid}/approve", projectId, baselineId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"));
  }

  @Test
  void recalculateSchedulingUpdatesActivities() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String a = createWorkItem("alice", projectId, "A");
    String b = createWorkItem("alice", projectId, "B");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/dependencies", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"predecessorId\":\""
                        + a
                        + "\",\"successorId\":\""
                        + b
                        + "\",\"type\":\"FS\"}"))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/scheduling/recalculate", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.projectId").value(projectId))
        .andExpect(jsonPath("$.updatedActivities").value(2))
        .andExpect(jsonPath("$.criticalPath", org.hamcrest.Matchers.hasSize(2)));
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
