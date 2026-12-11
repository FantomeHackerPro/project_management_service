package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.common.exception.AuthorizationUnavailableException;
import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.resilience.ResilienceExecutor;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import fr.ece.project_management_service.integration.security.dto.response.AuthorizationDecisionResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Implémentation réelle du client Security : appel REST sortant vers {@code POST
 * /api/v1/authorization/decisions} avec résilience (Resilience4j) — SEC-INT-F-001/002/009.
 *
 * <p><strong>Option B (PRD §4/§10)</strong> : le jeton transmis est le <strong>JWT utilisateur
 * entrant</strong>, tel quel, fourni par un accesseur d'infrastructure. Aucun jeton de service
 * (Client Credentials) n'est utilisé pour ce flux. Le jeton n'est jamais journalisé.
 *
 * <p><strong>Interprétation stricte (PRD §11)</strong> : seule une réponse {@code 200} portant
 * explicitement {@code decision=ALLOW} permet de poursuivre. {@code decision=DENY} est renvoyé tel
 * quel (le refus d'autorisation, traduit en 403 par l'appelant). Tous les autres cas — décision
 * absente ou inconnue, schéma inattendu, JSON invalide, {@code 400}, {@code 401}, {@code 403},
 * {@code 404}, {@code 429}, {@code 5xx}, expiration de délai, indisponibilité réseau ou absence de
 * jeton utilisateur — lèvent {@link AuthorizationUnavailableException} : l'opération protégée est
 * refusée (fail closed, SEC-INT-F-006/F-007/F-008, NF-001).
 *
 * <p><strong>Traçabilité (SEC-INT-F-009 / NF-002 / NF-004 / NF-008)</strong> : l'identifiant de
 * corrélation de la requête entrante est propagé à l'appel sortant ; {@code decisionId}, {@code
 * reasonCode}, {@code decision}, l'action, la ressource et la portée sont journalisés sans aucune
 * donnée sensible (ni `actorId`, ni jeton). La durée et l'issue de chaque appel alimentent la
 * métrique {@value #DECISION_METRIC} (p50/p95/p99 via Actuator), avec distinction des expirations
 * de délai.
 */
public class RestSecurityServiceClient implements SecurityServiceClient {

  /** Nom de la métrique Micrometer des appels de décision (SEC-INT-NF-002). */
  public static final String DECISION_METRIC = "aspen.security.decision";

  /** Valeur du tag {@code outcome} lorsqu'aucune décision exploitable n'a été obtenue. */
  private static final String OUTCOME_UNAVAILABLE = "UNAVAILABLE";

  /** Valeur du tag {@code error} en l'absence d'erreur. */
  private static final String ERROR_NONE = "NONE";

  /** Valeur du tag {@code error} pour un dépassement de délai. */
  private static final String ERROR_TIMEOUT = "TIMEOUT";

  /** Valeur du tag {@code error} pour toute autre indisponibilité. */
  private static final String ERROR_OTHER = "OTHER";

  private static final int MAX_CAUSE_DEPTH = 10;

  private static final Logger LOG = LoggerFactory.getLogger(RestSecurityServiceClient.class);

  private final RestClient restClient;
  private final Supplier<String> accessToken;
  private final String decisionPath;
  private final String correlationIdHeader;
  private final ResilienceExecutor resilience;
  private final MeterRegistry meterRegistry;

  public RestSecurityServiceClient(
      RestClient restClient,
      Supplier<String> accessToken,
      String decisionPath,
      String correlationIdHeader,
      ResilienceExecutor resilience,
      MeterRegistry meterRegistry) {
    this.restClient = restClient;
    this.accessToken = accessToken;
    this.decisionPath = decisionPath;
    this.correlationIdHeader = correlationIdHeader;
    this.resilience = resilience;
    this.meterRegistry = meterRegistry;
  }

  @Override
  public Decision decide(AuthorizationDecisionRequest request) {
    Timer.Sample sample = Timer.start(meterRegistry);
    try {
      String userToken = userToken();
      AuthorizationDecisionResponse response;
      try {
        response =
            resilience.execute(
                () ->
                    restClient
                        .post()
                        .uri(decisionPath)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .header(correlationIdHeader, CorrelationId.current())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(AuthorizationDecisionResponse.class));
      } catch (RuntimeException exception) {
        // PRD §11 : 400/401/403/404/409/429/5xx, timeout, erreur réseau ou JSON invalide.
        throw unavailable("appel de décision en échec", exception);
      }
      Optional<Decision> decision =
          response == null ? Optional.empty() : Decision.fromValue(response.decision());
      if (decision.isEmpty()) {
        // PRD §11 : décision absente ou inconnue ⇒ réponse considérée invalide.
        throw unavailable("décision absente ou inconnue dans la réponse", null);
      }
      record(sample, decision.get().name(), ERROR_NONE);
      // SEC-INT-F-009 / NF-008 : journalisation structurée, sans jeton ni identifiant d'acteur.
      LOG.info(
          "Décision Security : decision={} decisionId={} reasonCode={} action={} resourceType={}"
              + " resourceId={} scopeType={} correlationId={}",
          decision.get().name(),
          response.decisionId(),
          response.reasonCode(),
          request.action(),
          request.resourceType(),
          request.resourceId(),
          request.scopeType(),
          CorrelationId.current());
      return decision.get();
    } catch (AuthorizationUnavailableException exception) {
      record(sample, OUTCOME_UNAVAILABLE, isTimeout(exception) ? ERROR_TIMEOUT : ERROR_OTHER);
      throw exception;
    }
  }

  /** Enregistre la durée et l'issue de l'appel dans la métrique de décision (SEC-INT-NF-002). */
  private void record(Timer.Sample sample, String outcome, String error) {
    sample.stop(
        Timer.builder(DECISION_METRIC)
            .tag("outcome", outcome)
            .tag("error", error)
            .register(meterRegistry));
  }

  /** Distingue un dépassement de délai d'une autre indisponibilité, en parcourant la cause. */
  private static boolean isTimeout(Throwable failure) {
    Throwable cause = failure;
    for (int depth = 0; cause != null && depth < MAX_CAUSE_DEPTH; depth++) {
      if (cause instanceof TimeoutException || cause instanceof SocketTimeoutException) {
        return true;
      }
      cause = cause.getCause();
    }
    return false;
  }

  private String userToken() {
    try {
      return accessToken.get();
    } catch (RuntimeException exception) {
      throw unavailable("jeton d'accès utilisateur indisponible", exception);
    }
  }

  /**
   * Journalise la cause technique (jamais exposée au client) et construit le refus contrôlé
   * correspondant à un échec d'obtention de décision.
   */
  private static AuthorizationUnavailableException unavailable(
      String detail, RuntimeException cause) {
    LOG.warn(
        "Décision Security indisponible ou invalide : refus sécurisé (fail closed, SEC-INT-F-008)."
            + " correlationId={} detail={} cause={}",
        CorrelationId.current(),
        detail,
        cause == null ? "-" : cause.getMessage());
    return new AuthorizationUnavailableException(cause);
  }
}
