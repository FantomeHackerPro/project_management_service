package fr.ece.project_management_service.configs.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CORS explicite et restrictif (SEC-004, SEC-015, BP-047).
 *
 * <p>Par défaut, <strong>aucune</strong> origine n'est autorisée : l'ouverture est opt-in explicite
 * via {@code app.security.cors.allowed-origins} (liste). Le joker {@code *} est refusé lorsqu'il
 * est combiné à l'envoi d'identifiants (SEC-004), vérifié au démarrage.
 */
@ConfigurationProperties(prefix = "app.security.cors")
public record CorsProperties(
    List<String> allowedOrigins,
    List<String> allowedMethods,
    List<String> allowedHeaders,
    List<String> exposedHeaders,
    boolean allowCredentials,
    long maxAgeSeconds) {

  public CorsProperties {
    allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    allowedMethods =
        allowedMethods == null || allowedMethods.isEmpty()
            ? List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            : List.copyOf(allowedMethods);
    allowedHeaders =
        allowedHeaders == null || allowedHeaders.isEmpty()
            ? List.of("Authorization", "Content-Type", "X-Correlation-Id")
            : List.copyOf(allowedHeaders);
    exposedHeaders = exposedHeaders == null ? List.of() : List.copyOf(exposedHeaders);
    maxAgeSeconds = maxAgeSeconds > 0 ? maxAgeSeconds : 1800L;
  }

  /** {@code true} si le joker {@code *} est présent dans les origines autorisées. */
  public boolean hasWildcardOrigin() {
    return allowedOrigins.contains("*");
  }
}
