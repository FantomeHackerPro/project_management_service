package fr.ece.project_management_service.integration.identity;

import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.integration.auth.ServiceTokenProvider;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

/**
 * Implémentation réelle du client Identity : appel REST sortant avec identité de service (Client
 * Credentials) et résilience (Resilience4j) — KCB-006/009, SEC-020/023, BP-040.
 *
 * <p><strong>Fail closed</strong> : toute exception ou réponse invalide produit un profil de statut
 * {@link AspenAccountStatus#UNKNOWN} (refus des opérations protégées). Aucun jeton n'est
 * journalisé.
 *
 * <p>L'identifiant de corrélation de la requête courante est propagé à l'appel sortant (BP-036 /
 * KC-PM-011).
 *
 * <p>Le contrat REST/JSON reste provisoire (CON-008 / OQ-002) : chemin paramétré par {@code
 * app.integration.identity.profile-path}.
 */
public class RestIdentityClient implements IdentityClient {

  private static final Logger LOG = LoggerFactory.getLogger(RestIdentityClient.class);

  private final RestClient restClient;
  private final ServiceTokenProvider tokenProvider;
  private final String profilePath;
  private final String correlationIdHeader;
  private final ResilienceExecutor resilience;

  public RestIdentityClient(
      RestClient restClient,
      ServiceTokenProvider tokenProvider,
      String profilePath,
      String correlationIdHeader,
      ResilienceExecutor resilience) {
    this.restClient = restClient;
    this.tokenProvider = tokenProvider;
    this.profilePath = profilePath;
    this.correlationIdHeader = correlationIdHeader;
    this.resilience = resilience;
  }

  @Override
  public IdentityProfile resolve(String userId) {
    try {
      IdentityProfile profile =
          resilience.execute(
              () ->
                  restClient
                      .get()
                      .uri(profilePath, userId)
                      .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProvider.bearerToken())
                      .header(correlationIdHeader, CorrelationId.current())
                      .retrieve()
                      .body(IdentityProfile.class));
      if (profile == null || profile.userId() == null) {
        LOG.warn("Réponse Identity invalide : statut indéterminé (fail closed, SEC-023).");
        return IdentityProfile.unknown(userId);
      }
      return profile;
    } catch (RuntimeException exception) {
      LOG.warn(
          "Identity indisponible ou réponse illisible : statut indéterminé (fail closed, SEC-023) : {}",
          exception.getMessage());
      return IdentityProfile.unknown(userId);
    }
  }
}
