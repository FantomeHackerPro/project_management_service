package fr.ece.project_management_service.configs.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Durcissement du transport et des en-têtes de sécurité (SEC-012 / SEC-015 / BP-047).
 *
 * <p>Préfixe {@code app.security}. {@code requireHttps} impose le canal sécurisé hors local
 * (SEC-012) ; les sous-arbres {@code app.security.jwt} et {@code app.security.cors} sont portés par
 * leurs propres enregistrements.
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(Boolean requireHttps, Long hstsMaxAgeSeconds) {

  /** Durée par défaut de {@code Strict-Transport-Security} : 1 an. */
  public static final long DEFAULT_HSTS_MAX_AGE_SECONDS = 31_536_000L;

  public SecurityProperties {
    requireHttps = requireHttps != null && requireHttps;
    hstsMaxAgeSeconds =
        hstsMaxAgeSeconds != null && hstsMaxAgeSeconds > 0
            ? hstsMaxAgeSeconds
            : DEFAULT_HSTS_MAX_AGE_SECONDS;
  }

  /** {@code true} si le canal sécurisé (HTTPS) est exigé. */
  public boolean isRequireHttps() {
    return requireHttps;
  }
}
