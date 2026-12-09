package fr.ece.project_management_service.configs.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ece.project_management_service.support.AbstractPostgresIT;
import java.time.Instant;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vérifie la chaîne de sécurité : 401 sans jeton, 200 avec jeton, 403 si droits insuffisants
 * (SEC-006 / SEC-007 / SEC-008).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({SecurityConfigIT.TestEndpoints.class, SecurityConfigIT.StubJwtDecoderConfig.class})
class SecurityConfigIT extends AbstractPostgresIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void requestWithoutTokenIsRejectedWith401Json() throws Exception {
    mockMvc
        .perform(get("/api/v1/_test/protected"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void requestWithValidTokenIsAccepted() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/_test/protected").header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
        .andExpect(status().isOk())
        .andExpect(content().string("ok"));
  }

  @Test
  void requestWithInsufficientScopeIsForbiddenWith403Json() throws Exception {
    mockMvc
        .perform(get("/api/v1/_test/admin").header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void publicHealthEndpointIsAccessibleWithoutToken() throws Exception {
    mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  /** Points d'entrée de test : protégé (authentifié) et restreint (rôle technique). */
  @RestController
  static class TestEndpoints {

    @GetMapping("/api/v1/_test/protected")
    String protectedEndpoint() {
      return "ok";
    }

    @GetMapping("/api/v1/_test/admin")
    @PreAuthorize("hasAuthority('SCOPE_pms.admin')")
    String adminEndpoint() {
      return "ok";
    }
  }

  /** Remplace le décodeur JWT réel par un jeton de test déterministe. */
  @TestConfiguration
  static class StubJwtDecoderConfig {

    @Bean
    @Primary
    JwtDecoder stubJwtDecoder() {
      return token ->
          Jwt.withTokenValue(token)
              .header("alg", "none")
              .subject("test-user")
              .issuedAt(Instant.now())
              .expiresAt(Instant.now().plusSeconds(300))
              .build();
    }
  }
}
