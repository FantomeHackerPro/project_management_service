package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.integration.auth.ServiceTokenProvider;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Implémentation réelle du client Security : appel REST sortant avec identité de service (Client
 * Credentials) et résilience (Resilience4j) — SEC-018/019/020, BP-040.
 *
 * <p><strong>Fail closed</strong> : toute exception (indisponibilité, expiration de délai, réponse
 * illisible) ou décision non reconnue produit {@link SecurityDecision#DENY} (SEC-019 / KCB-014).
 * Aucun secret ou jeton n'est journalisé (PMS §15).
 *
 * <p>Le contrat REST/JSON reste provisoire (CON-008 / OQ-002) : chemin et corps sont paramétrés.
 */
public class RestSecurityDecisionClient implements SecurityDecisionClient {

  private static final Logger LOG = LoggerFactory.getLogger(RestSecurityDecisionClient.class);

  private final RestClient restClient;
  private final ServiceTokenProvider tokenProvider;
  private final String decisionPath;
  private final ResilienceExecutor resilience;

  public RestSecurityDecisionClient(
      RestClient restClient,
      ServiceTokenProvider tokenProvider,
      String decisionPath,
      ResilienceExecutor resilience) {
    this.restClient = restClient;
    this.tokenProvider = tokenProvider;
    this.decisionPath = decisionPath;
    this.resilience = resilience;
  }

  @Override
  public SecurityDecision decide(SecurityDecisionRequest request) {
    try {
      SecurityDecisionResponse response =
          resilience.execute(
              () ->
                  restClient
                      .post()
                      .uri(decisionPath)
                      .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProvider.bearerToken())
                      .contentType(MediaType.APPLICATION_JSON)
                      .body(request)
                      .retrieve()
                      .body(SecurityDecisionResponse.class));
      return SecurityDecision.parse(response == null ? null : response.decision());
    } catch (RuntimeException exception) {
      LOG.warn(
          "Décision Security indisponible ou invalide : refus sécurisé (fail closed, SEC-019) : {}",
          exception.getMessage());
      return SecurityDecision.DENY;
    }
  }
}
