package fr.ece.project_management_service.configs.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Vérifie la politique CORS explicite et restrictive (SEC-004 / SEC-015 / BP-047) : aucune origine
 * par défaut, joker refusé avec identifiants, valeurs par défaut bornées.
 */
class CorsConfigTest {

  private final CorsConfig config = new CorsConfig();

  @Test
  void wildcardOriginWithCredentialsIsRejectedAtStartup() {
    CorsProperties properties = new CorsProperties(List.of("*"), null, null, null, true, 0);

    assertThatThrownBy(() -> config.corsConfigurationSource(properties))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("SEC-004");
  }

  @Test
  void explicitOriginsAreRegisteredWithoutCredentials() {
    CorsProperties properties =
        new CorsProperties(List.of("https://app.example.com"), null, null, null, false, 0);

    CorsConfigurationSource source = config.corsConfigurationSource(properties);
    CorsConfiguration resolved =
        source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/organizations"));

    assertThat(resolved).isNotNull();
    assertThat(resolved.getAllowedOrigins()).containsExactly("https://app.example.com");
    assertThat(resolved.getAllowCredentials()).isFalse();
    assertThat(resolved.getMaxAge()).isEqualTo(1800L);
  }

  @Test
  void defaultsApplyWhenListsAreEmpty() {
    CorsProperties properties = new CorsProperties(List.of(), null, null, null, false, 0);

    assertThat(properties.allowedOrigins()).isEmpty();
    assertThat(properties.hasWildcardOrigin()).isFalse();
    assertThat(properties.allowedMethods())
        .containsExactly("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    assertThat(properties.allowedHeaders())
        .containsExactly("Authorization", "Content-Type", "X-Correlation-Id");
    assertThat(properties.maxAgeSeconds()).isEqualTo(1800L);
  }
}
