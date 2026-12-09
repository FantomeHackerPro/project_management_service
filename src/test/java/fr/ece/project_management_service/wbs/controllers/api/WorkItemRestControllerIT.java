package fr.ece.project_management_service.wbs.controllers.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * Intégration HTTP du module {@code wbs} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet, 404 cloisonné) et les règles
 * clés : hiérarchie cohérente, <strong>cycle interdit</strong> (CON-004, test négatif) et
 * restitution de l'ordre (PMS-WBS-005).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(WorkItemRestControllerIT.StubJwtDecoderConfig.class)
class WorkItemRestControllerIT extends AbstractPostgresIT {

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

  private String createWorkItem(String actor, String projectId, String parentId, String name)
      throws Exception {
    String parentFragment = parentId == null ? "" : ",\"parentId\":\"" + parentId + "\"";
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/work-items", projectId)
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"TASK\",\"name\":\"" + name + "\"" + parentFragment + "}"))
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
            post("/api/v1/projects/{id}/work-items", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TASK\",\"name\":\"X\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createReturns201WithDefaultStatusAndOrder() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/work-items", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TASK\",\"name\":\"Alpha\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.projectId").value(projectId))
        .andExpect(jsonPath("$.status").value("TODO"))
        .andExpect(jsonPath("$.sortOrder").value(0));
  }

  @Test
  void createInForeignProjectIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/work-items", projectId)
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TASK\",\"name\":\"Intrusion\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownWorkItemReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/work-items/{wid}", projectId, UUID.randomUUID())
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void moveMakingItemItsOwnAncestorIsRejectedWith422() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String parent = createWorkItem("alice", projectId, null, "Parent");
    String child = createWorkItem("alice", projectId, parent, "Child");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/work-items/{wid}/move", projectId, parent)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"parentId\":\"" + child + "\"}"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void moveReordersSiblingsAndListRestoresOrder() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    createWorkItem("alice", projectId, null, "A");
    String second = createWorkItem("alice", projectId, null, "B");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/work-items/{wid}/move", projectId, second)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"position\":0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sortOrder").value(0));

    mockMvc
        .perform(get("/api/v1/projects/{id}/work-items", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].name").value("B"))
        .andExpect(jsonPath("$.content[1].name").value("A"));
  }

  @Test
  void deleteRemovesWorkItem() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, null, "ToDelete");

    mockMvc
        .perform(
            delete("/api/v1/projects/{id}/work-items/{wid}", projectId, workItemId)
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/work-items/{wid}", projectId, workItemId)
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound());
  }

  @Test
  void createMilestoneReturns201() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/milestones", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"M1\",\"date\":\"" + Instant.now() + "\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.projectId").value(projectId))
        .andExpect(jsonPath("$.name").value("M1"));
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
