package fr.ece.project_management_service.organisation.controllers.api;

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
 * Intégration HTTP du module {@code organisation} sur PostgreSQL réel (Testcontainers + MockMvc).
 *
 * <p>Couvre les portes de sécurité attendues (PROMPT PHASE 2 §4) : 401 sans jeton, 403 pour un
 * acteur non autorisé, 201/200 pour les opérations valides, ainsi que les tests négatifs
 * d'isolation inter-organisation (anti-IDOR). Le sujet du jeton de test porte le nom de l'acteur («
 * alice », « bob ») pour distinguer plusieurs identités dans un même scénario.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(OrganizationRestControllerIT.StubJwtDecoderConfig.class)
class OrganizationRestControllerIT extends AbstractPostgresIT {

  private static final String AUTH = HttpHeaders.AUTHORIZATION;

  @Autowired private MockMvc mockMvc;

  private String createOrganization(String actor, String name) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/v1/organizations")
                    .header(AUTH, "Bearer " + actor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\",\"description\":\"desc\"}"))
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
            post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Acme\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void createReturns201AndAssignsActorAsOwner() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/organizations")
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Acme\",\"description\":\"desc\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.name").value("Acme"))
        .andExpect(jsonPath("$.ownerUserId").value("alice"))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void createRejectsBlankNameWith400() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/organizations")
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void ownerCanViewOwnOrganization() throws Exception {
    String organizationId = createOrganization("alice", "Owned-" + UUID.randomUUID());

    mockMvc
        .perform(get("/api/v1/organizations/{id}", organizationId).header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(organizationId));
  }

  @Test
  void outsiderCannotViewOrganizationWith403() throws Exception {
    String organizationId = createOrganization("alice", "Private-" + UUID.randomUUID());

    mockMvc
        .perform(get("/api/v1/organizations/{id}", organizationId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void unknownOrganizationReturns404() throws Exception {
    mockMvc
        .perform(get("/api/v1/organizations/{id}", UUID.randomUUID()).header(AUTH, "Bearer alice"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void listIsIsolatedPerActor() throws Exception {
    String organizationId = createOrganization("alice", "Listed-" + UUID.randomUUID());

    // Tri explicite (plus récent d'abord) et page large : la base est partagée entre classes d'IT,
    // donc le tri par défaut (non ordonné) ne garantit pas que l'organisation créée soit sur la
    // première page.
    mockMvc
        .perform(
            get("/api/v1/organizations")
                .param("sort", "createdAt,desc")
                .param("size", "100")
                .header(AUTH, "Bearer alice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == '" + organizationId + "')]").isNotEmpty());

    mockMvc
        .perform(
            get("/api/v1/organizations")
                .param("sort", "createdAt,desc")
                .param("size", "100")
                .header(AUTH, "Bearer bob"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == '" + organizationId + "')]").isEmpty());
  }

  @Test
  void outsiderCannotListMembersWith403() throws Exception {
    String organizationId = createOrganization("alice", "Members-" + UUID.randomUUID());

    mockMvc
        .perform(
            get("/api/v1/organizations/{id}/members", organizationId).header(AUTH, "Bearer bob"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void ownerCanAddMemberAndMemberCanThenView() throws Exception {
    String organizationId = createOrganization("alice", "Shared-" + UUID.randomUUID());

    mockMvc
        .perform(
            post("/api/v1/organizations/{id}/members", organizationId)
                .header(AUTH, "Bearer alice")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"bob\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value("bob"))
        .andExpect(jsonPath("$.status").value("ACTIVE"));

    mockMvc
        .perform(get("/api/v1/organizations/{id}", organizationId).header(AUTH, "Bearer bob"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(organizationId));
  }

  /**
   * Décodeur JWT de test : le sujet porte la valeur du jeton (nom d'acteur) pour distinguer les
   * identités.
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
