package fr.ece.project_management_service.integration.authorization;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.IdentityProfile;
import fr.ece.project_management_service.integration.security.SecurityDecision;
import fr.ece.project_management_service.integration.security.SecurityDecisionClient;
import fr.ece.project_management_service.integration.security.SecurityDecisionRequest;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Premier maillon de la chaîne d'autorisation des opérations métier protégées (KC-PM-004/005/007).
 *
 * <p>Un JWT valide n'est pas une autorisation métier (SEC-018). Avant toute opération protégée, le
 * PMS vérifie, dans l'ordre : (1) le <strong>statut du compte ASPEN</strong> auprès d'Identity —
 * statut {@link fr.ece.project_management_service.integration.identity.AspenAccountStatus#UNKNOWN}
 * (indéterminé, indisponibilité) vaut non actif (SEC-023 / KC-PM-007) ; (2) la
 * <strong>décision</strong> du Security Service — toute réponse autre que {@code ALLOW} (y compris
 * une indisponibilité, fail closed) vaut refus (SEC-019 / KC-PM-005).
 *
 * <p>Le <strong>contrôle de périmètre</strong> local (Owner / membre actif / créateur) reste porté
 * par la garde d'autorisation du module concerné (KC-PM-009) : c'est le troisième maillon de la
 * chaîne, appliqué après ceux-ci.
 *
 * <p><strong>Fail closed</strong> : tout échec se traduit par {@link AccessDeniedException} (403),
 * sans divulguer la cause exacte du refus.
 */
@Component
public class AuthorizationChain {

  private final IdentityClient identityClient;
  private final SecurityDecisionClient securityDecisionClient;
  private final CurrentActor currentActor;

  public AuthorizationChain(
      IdentityClient identityClient,
      SecurityDecisionClient securityDecisionClient,
      CurrentActor currentActor) {
    this.identityClient = identityClient;
    this.securityDecisionClient = securityDecisionClient;
    this.currentActor = currentActor;
  }

  /**
   * Vérifie les deux premiers maillons de la chaîne pour l'acteur authentifié.
   *
   * @param action action soumise à autorisation (par ex. {@code organization.create})
   * @param resourceType type de ressource visée (par ex. {@code ORGANIZATION})
   * @param resourceId identifiant de la ressource visée (peut être {@code null})
   * @param organizationId contexte organisation (peut être {@code null})
   * @param projectId contexte projet (peut être {@code null})
   * @param attributes attributs d'évaluation (jamais de secret)
   * @return l'identifiant de l'acteur authentifié
   * @throws AccessDeniedException si le compte ASPEN n'est pas actif, si la décision Security n'est
   *     pas {@code ALLOW}, ou si aucun acteur n'est authentifié
   */
  public String requireAuthorized(
      String action,
      String resourceType,
      String resourceId,
      UUID organizationId,
      UUID projectId,
      Map<String, Object> attributes) {
    String actor = currentActor.userId();
    IdentityProfile profile = identityClient.resolve(actor);
    if (!profile.status().allowsAccess()) {
      throw new AccessDeniedException(
          "Compte ASPEN non actif ou statut indéterminé : opération refusée (SEC-023).");
    }
    // KC-PM-002 : l'identifiant métier ASPEN (user_identity.id) est résolu à la demande via
    // Identity
    // et transmis à Security. Tant que le contrat Identity ne l'expose pas (OQ-B/OQ-C), le `sub`
    // est
    // utilisé comme repli documenté.
    String businessActor =
        profile.userIdentityId() == null || profile.userIdentityId().isBlank()
            ? actor
            : profile.userIdentityId();
    SecurityDecision decision =
        securityDecisionClient.decide(
            new SecurityDecisionRequest(
                businessActor,
                action,
                resourceType,
                resourceId,
                organizationId,
                projectId,
                attributes));
    if (decision != SecurityDecision.ALLOW) {
      throw new AccessDeniedException("Décision Security refusée : opération refusée (SEC-019).");
    }
    return actor;
  }
}
