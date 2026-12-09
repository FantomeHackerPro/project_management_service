package fr.ece.project_management_service.projet.controllers.api;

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
 * Intégration HTTP du module {@code projet} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité attendues (PROMPT PHASE 2 §4) : 401 sans jeton, 403 pour un
 * acteur non autorisé (hors organisation ou hors projet), 201/200 pour les opérations valides,
 * ainsi que les tests négatifs d'isolation inter-organisation (anti-IDOR). Le sujet du jeton de
 * test porte le nom de l'acteur (« alice », « bob »).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ProjectRestControllerIT.StubJwtDecoderConfig.class)
class ProjectRestControllerIT extends AbstractPostgresIT {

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

  private String createProject(String actor, String organizationId, String name) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/projects")
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"organizationId\":\""
                            + organizationId
                            + "\",\"name\":\""
                            + name
                            + "\"}"))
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
            post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + UUID.randomUUID() + "\",\"name\":\"P\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createReturns201AndAssignsActorAsCreator() throws Exception {
    String organizationId = createOrganization("alice");

    mockMvc
        .perform(
            post("/api/v1/projects")
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + organizationId + "\",\"name\":\"Alpha\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.organizationId").value(organizationId))
        .andExpect(jsonPath("$.creatorUserId").value("alice"))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void createOutsideOrganizationIsForbiddenWith403() throws Exception {
    String organizationId = createOrganization("alice");

    mockMvc
        .perform(
            post("/api/v1/projects")
                .header(AUTH, "Bearer bob")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + organizationId + "\",\"name\":\"Intrusion\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void createRejectsInvalidDateRangeWith422() throws Exception {
    String organizationId = createOrganization("alice");

    mockMvc
        .perform(
            post("/api/v1/projects")
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"organizationId\":\""
                        + organizationId
                        + "\",\"name\":\"Dates\",\"startDate\":\"2026-02-01\","
                        + "\"endDate\":\"2026-01-01\"}"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));
  }

  @Test
  void ownerCanViewOwnProject() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Owned");

    mockMvc
        .perform(get("/api/v1/projects/{id}", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(projectId));
  }

  @Test
  void outsiderCannotViewProjectWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Private");

    mockMvc
        .perform(get("/api/v1/projects/{id}", projectId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownProjectReturns404() throws Exception {
    mockMvc
        .perform(get("/api/v1/projects/{id}", UUID.randomUUID()).header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void archiveThenRestoreChangesStatus() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Lifecycle");

    mockMvc
        .perform(post("/api/v1/projects/{id}/archive", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ARCHIVED"));

    mockMvc
        .perform(post("/api/v1/projects/{id}/restore", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void creatorCanAddMemberAndMemberCanThenView() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Shared");

    mockMvc
        .perform(
            post("/api/v1/projects/{id}/members", projectId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"bob\",\"role\":\"DEV\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value("bob"))
        .andExpect(jsonPath("$.status").value("ACTIVE"));

    mockMvc
        .perform(get("/api/v1/projects/{id}", projectId).header(AUTH, "Bearer bob"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(projectId));
  }

  @Test
  void outsiderCannotListMembersWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Members");

    mockMvc
        .perform(get("/api/v1/projects/{id}/members", projectId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void deleteRemovesProject() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "ToDelete");

    mockMvc
        .perform(delete("/api/v1/projects/{id}", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/v1/projects/{id}", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound());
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
