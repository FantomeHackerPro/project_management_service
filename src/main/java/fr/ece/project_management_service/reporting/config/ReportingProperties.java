package fr.ece.project_management_service.reporting.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriétés du module {@code reporting}.
 *
 * <p>Préfixe {@code app.reporting}. Le <strong>partage externe</strong> des rapports est
 * <strong>désactivé par défaut</strong> (OQ-010, PMS-REP-005) : les exports restent dans le
 * périmètre interne du projet tant que le drapeau n'est pas explicitement activé par
 * l'exploitation.
 */
@ConfigurationProperties(prefix = "app.reporting")
public record ReportingProperties(Boolean externalSharingEnabled) {

  public ReportingProperties {
    externalSharingEnabled = externalSharingEnabled != null && externalSharingEnabled;
  }

  /** Le partage externe des rapports est-il activé ? (défaut : non). */
  public boolean isExternalSharingEnabled() {
    return Boolean.TRUE.equals(externalSharingEnabled);
  }
}
