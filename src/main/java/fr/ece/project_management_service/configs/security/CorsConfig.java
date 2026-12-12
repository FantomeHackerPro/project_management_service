package fr.ece.project_management_service.configs.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Source CORS explicite consommée par la chaîne de sécurité ({@code http.cors()}).
 *
 * <p>Les origines autorisées proviennent de {@link CorsProperties}. Sans configuration, la liste
 * est vide : le navigateur bloque toute requête cross-origin. Un joker {@code *} combiné à des
 * identifiants fait échouer le démarrage.
 */
@Configuration
public class CorsConfig {

  @Bean
  CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
    if (properties.hasWildcardOrigin() && properties.allowCredentials()) {
      throw new IllegalStateException(
          "CORS invalide : origine joker '*' interdite avec les identifiants.");
    }
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(properties.allowedOrigins());
    configuration.setAllowedMethods(properties.allowedMethods());
    configuration.setAllowedHeaders(properties.allowedHeaders());
    configuration.setExposedHeaders(properties.exposedHeaders());
    configuration.setAllowCredentials(properties.allowCredentials());
    configuration.setMaxAge(properties.maxAgeSeconds());

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }
}
