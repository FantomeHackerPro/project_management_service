package fr.ece.project_management_service.ressource.controllers.api;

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
 * Intégration HTTP du module {@code ressource} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité (401 sans jeton, 403 hors projet, 404 cloisonné) et les règles
 * clés : ressources rattachées au périmètre projet, affectations à des activités, <strong>détection
 * non destructive</strong> des conflits de charge (PMS-RES-004/005) et confirmation auditée d'une
 * exception de surcharge (PMS-RES-006).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RessourceRestControllerIT.StubJwtDecoderConfig.class)
class RessourceRestControllerIT extends AbstractPostgresIT {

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

  private String createResource(String actor, String projectId, String capacity) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects/{id}/resources", projectId)
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"type\":\"HUMAN\",\"name\":\"Alice\",\"capacity\":" + capacity + "}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void assign(
      String actor, String projectId, String resourceId, String workItemId, String units)
      throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources/{rid}/assignments", projectId, resourceId)
                .header(AUTH, "Bearer " + actor)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"workItemId\":\"" + workItemId + "\",\"units\":" + units + "}"))
        .andExpect(status().isCreated());
  }

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"HUMAN\",\"name\":\"Alice\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createResourceReturns201() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"EQUIPMENT\",\"name\":\"Grue\",\"capacity\":5}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("EQUIPMENT"))
        .andExpect(jsonPath("$.name").value("Grue"))
        .andExpect(jsonPath("$.capacity").value(5));
  }

  @Test
  void assignResourceToWorkItemPersistsUnits() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "A");
    String resourceId = createResource("alice", projectId, "10");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources/{rid}/assignments", projectId, resourceId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"workItemId\":\"" + workItemId + "\",\"units\":4}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.workItemId").value(workItemId))
        .andExpect(jsonPath("$.units").value(4));
  }

  @Test
  void detectConflictsFlagsOverloadedResource() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String workItemId = createWorkItem("alice", projectId, "A");
    String resourceId = createResource("alice", projectId, "10");

    assign("alice", projectId, resourceId, workItemId, "6");
    assign("alice", projectId, resourceId, workItemId, "6");

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/resource-conflicts", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
        .andExpect(jsonPath("$[0].resourceId").value(resourceId))
        .andExpect(jsonPath("$[0].overloaded").value(true))
        .andExpect(jsonPath("$[0].assignedUnits").value(12))
        .andExpect(
            jsonPath("$[0].suggestions", org.hamcrest.Matchers.not(org.hamcrest.Matchers.empty())));
  }

  @Test
  void overloadExceptionIsConfirmedAndScoped() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);
    String resourceId = createResource("alice", projectId, "10");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/overload-exceptions", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"resourceId\":\""
                        + resourceId
                        + "\",\"periodStart\":\""
                        + Instant.parse("2026-05-01T00:00:00Z")
                        + "\",\"periodEnd\":\""
                        + Instant.parse("2026-05-02T00:00:00Z")
                        + "\",\"reason\":\"pic\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.resourceId").value(resourceId))
        .andExpect(jsonPath("$.confirmedByUserId").value("alice"));
  }

  @Test
  void resourceInForeignProjectIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/resources", projectId)
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"HUMAN\",\"name\":\"Alice\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownResourceReturns404() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId);

    mockMvc
        .perform(
            get("/api/v1/projects/{id}/resources/{rid}", projectId, UUID.randomUUID())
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
