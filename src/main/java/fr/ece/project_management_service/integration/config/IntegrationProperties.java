package fr.ece.project_management_service.integration.config;

import jakarta.validation.constraints.AssertTrue;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriétés du module {@code integration} (clients sortants Identity &amp; Security).
 *
 * <p>Préfixe {@code app.integration}. Le contrat du client Security est celui du PRD §6 (route
 * {@code /api/v1/authorization/decisions}) et le flux de décision transmet le JWT utilisateur
 * entrant, sans identité de service (option B, PRD §4/§10) : les identités techniques (Client
 * Credentials) ne servent plus qu'aux appels Identity. Chaque client fonctionne en mode {@code
 * stub} (défaut, documenté) ou {@code rest} (implémentation réelle, Resilience4j). Des valeurs par
 * défaut sûres sont appliquées si une sous-propriété est absente (BP-041 / BP-042).
 *
 * <p>La cohérence interne (identifiants techniques partiels) est validée par {@code @Validated}
 * (BP-042) ; l'interdiction du mode stub hors profils autorisés et la présence des paramètres
 * requis en environnement réel relèvent du contrôle de démarrage dédié (KC-PM-008).
 */
@Validated
@ConfigurationProperties(prefix = "app.integration")
public record IntegrationProperties(
    Security security,
    Identity identity,
    ClientCredentials clientCredentials,
    Resilience resilience) {

  /** Mode d'implémentation par défaut : stub documenté (contrat non validé). */
  public static final String MODE_STUB = "stub";

  /** Mode d'implémentation réel : appel REST sortant. */
  public static final String MODE_REST = "rest";

  public IntegrationProperties {
    security = security == null ? Security.defaults() : security;
    identity = identity == null ? Identity.defaults() : identity;
    clientCredentials =
        clientCredentials == null ? ClientCredentials.defaults() : clientCredentials;
    resilience = resilience == null ? Resilience.defaults() : resilience;
  }

  /** Client de décision Security (ALLOW/DENY). */
  public record Security(String mode, String baseUrl, String decisionPath, String stubDecision) {

    public static Security defaults() {
      return new Security(MODE_STUB, "", "/api/v1/authorization/decisions", "DENY");
    }

    public Security {
      mode = blankTo(mode, MODE_STUB);
      baseUrl = baseUrl == null ? "" : baseUrl;
      decisionPath = blankTo(decisionPath, "/api/v1/authorization/decisions");
      stubDecision = blankTo(stubDecision, "DENY");
    }
  }

  /** Client Identity (résolution d'identité + statut du compte ASPEN). */
  public record Identity(String mode, String baseUrl, String profilePath, String stubStatus) {

    public static Identity defaults() {
      return new Identity(MODE_STUB, "", "/api/v1/users/{userId}", "INACTIVE");
    }

    public Identity {
      mode = blankTo(mode, MODE_STUB);
      baseUrl = baseUrl == null ? "" : baseUrl;
      profilePath = blankTo(profilePath, "/api/v1/users/{userId}");
      stubStatus = blankTo(stubStatus, "INACTIVE");
    }
  }

  /** Identité de service dédiée + Client Credentials (SEC-020 / KCB-006). */
  public record ClientCredentials(
      String tokenUri, String clientId, String clientSecret, List<String> scopes) {

    public static ClientCredentials defaults() {
      return new ClientCredentials("", "", "", List.of());
    }

    public ClientCredentials {
      tokenUri = tokenUri == null ? "" : tokenUri;
      clientId = clientId == null ? "" : clientId;
      clientSecret = clientSecret == null ? "" : clientSecret;
      scopes = scopes == null ? List.of() : List.copyOf(scopes);
    }
  }

  /** Résilience des appels sortants (BP-040 / PMS-NFR-006). */
  public record Resilience(
      int maxAttempts,
      Duration waitDuration,
      float failureRateThreshold,
      int slidingWindowSize,
      Duration openStateDuration,
      Duration connectTimeout,
      Duration readTimeout) {

    public static Resilience defaults() {
      return new Resilience(
          3,
          Duration.ofMillis(200),
          50f,
          10,
          Duration.ofSeconds(10),
          Duration.ofSeconds(1),
          Duration.ofSeconds(2));
    }

    public Resilience {
      maxAttempts = maxAttempts >= 1 ? maxAttempts : 1;
      waitDuration = waitDuration == null ? Duration.ofMillis(200) : waitDuration;
      failureRateThreshold =
          failureRateThreshold > 0f && failureRateThreshold <= 100f ? failureRateThreshold : 50f;
      slidingWindowSize = slidingWindowSize >= 1 ? slidingWindowSize : 10;
      openStateDuration = openStateDuration == null ? Duration.ofSeconds(10) : openStateDuration;
      connectTimeout = connectTimeout == null ? Duration.ofSeconds(1) : connectTimeout;
      readTimeout = readTimeout == null ? Duration.ofSeconds(2) : readTimeout;
    }
  }

  /**
   * Vérifie la cohérence des identifiants techniques (BP-042) : ils doivent être tous renseignés ou
   * tous absents. Une configuration partielle (ex. {@code client-id} sans secret) fait échouer le
   * démarrage plutôt que de produire un appel d'authentification invalide.
   */
  @AssertTrue(
      message =
          "Identifiants techniques incomplets : token-uri, client-id et client-secret doivent être"
              + " tous renseignés ou tous absents.")
  public boolean isClientCredentialsConsistent() {
    boolean anyPresent =
        !clientCredentials.tokenUri().isBlank()
            || !clientCredentials.clientId().isBlank()
            || !clientCredentials.clientSecret().isBlank();
    boolean allPresent =
        !clientCredentials.tokenUri().isBlank()
            && !clientCredentials.clientId().isBlank()
            && !clientCredentials.clientSecret().isBlank();
    return !anyPresent || allPresent;
  }

  private static String blankTo(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }
}
