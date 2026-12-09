package fr.ece.project_management_service.configs.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriétés applicatives préfixées par {@code app}.
 *
 * <p>Configuration externalisée (BP-041). Des valeurs par défaut sûres sont appliquées si une
 * propriété est absente.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Api api, CorrelationId correlationId, Payload payload) {

  public AppProperties {
    api = api == null ? new Api("v1") : api;
    correlationId = correlationId == null ? new CorrelationId("X-Correlation-Id") : correlationId;
    payload = payload == null ? new Payload(1_048_576L) : payload;
  }

  /** Version d'API exposée (ex. {@code v1}). */
  public record Api(String version) {
    public Api {
      version = version == null || version.isBlank() ? "v1" : version;
    }
  }

  /** En-tête HTTP transportant l'identifiant de corrélation. */
  public record CorrelationId(String header) {
    public CorrelationId {
      header = header == null || header.isBlank() ? "X-Correlation-Id" : header;
    }
  }

  /** Limite de taille des corps de requête entrants. */
  public record Payload(long maxSizeBytes) {
    public Payload {
      maxSizeBytes = maxSizeBytes > 0 ? maxSizeBytes : 1_048_576L;
    }
  }
}
