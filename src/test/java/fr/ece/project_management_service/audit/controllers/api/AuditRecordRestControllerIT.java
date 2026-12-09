package fr.ece.project_management_service.audit.controllers.api;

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
 * Intégration HTTP de la piste d'audit (module {@code audit}) sur PostgreSQL réel (Testcontainers +
 * MockMvc).
 *
 * <p>Vérifie le périmètre (anti-IDOR) de l'endpoint {@code GET /api/v1/projects/{projectId}/audit}
 * : 401 sans jeton, 200 pour le créateur (la création de projet est journalisée), 403 pour un
 * acteur hors projet, 404 pour un projet inconnu.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AuditRecordRestControllerIT.StubJwtDecoderConfig.class)
class AuditRecordRestControllerIT extends AbstractPostgresIT {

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
        .perform(get("/api/v1/projects/{id}/audit", UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void creatorReadsProjectAuditContainingCreationEvent() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Audited");

    mockMvc
        .perform(get("/api/v1/projects/{id}/audit", projectId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content[0].resourceType").value("PROJECT"))
        .andExpect(jsonPath("$.content[0].action").value("CREATE"))
        .andExpect(jsonPath("$.content[0].actorUserId").value("alice"));
  }

  @Test
  void outsiderCannotReadProjectAuditWith403() throws Exception {
    String organizationId = createOrganization("alice");
    String projectId = createProject("alice", organizationId, "Private");

    mockMvc
        .perform(get("/api/v1/projects/{id}/audit", projectId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownProjectReturns404() throws Exception {
    mockMvc
        .perform(get("/api/v1/projects/{id}/audit", UUID.randomUUID()).header(AUTH, "Bearer alice"))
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
