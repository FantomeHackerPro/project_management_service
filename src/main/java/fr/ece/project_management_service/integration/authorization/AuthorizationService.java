package fr.ece.project_management_service.integration.authorization;

import java.util.Map;
import java.util.UUID;

/**
 * Point de contrôle d'autorisation des opérations métier protégées (SEC-INT-F-005 à F-008).
 *
 * <p>Il enchaîne, avant toute opération protégée : (1) le <strong>statut du compte ASPEN</strong>
 * auprès d'Identity ; (2) la <strong>décision du Security Service</strong>, demandée avec le JWT
 * utilisateur entrant. Le contrôle de périmètre local (propriétaire, membre actif, créateur) reste
 * porté par la garde du module concerné et s'applique <strong>après</strong> cet appel.
 *
 * <p><strong>Fail closed</strong> : un refus de décision lève {@code AccessDeniedException} (403) ;
 * une absence de décision exploitable lève {@code AuthorizationUnavailableException} (503). Dans
 * les deux cas, l'opération métier n'est pas exécutée (SEC-INT-F-007 / F-008).
 */
public interface AuthorizationService {

  /**
   * Exige une décision {@code ALLOW} pour l'action demandée sur la portée indiquée.
   *
   * @param action action soumise à autorisation (par ex. {@code organization.create})
   * @param resourceType type de ressource visée (par ex. {@code ORGANIZATION})
   * @param resourceId identifiant de la ressource visée (peut être {@code null})
   * @param organizationId contexte organisation contrôlé par le PMS (peut être {@code null})
   * @param projectId contexte projet contrôlé par le PMS (peut être {@code null})
   * @param attributes attributs d'évaluation nécessaires à la décision (jamais de secret)
   * @return l'identifiant de l'acteur authentifié
   */
  String requirePermission(
      String action,
      String resourceType,
      String resourceId,
      UUID organizationId,
      UUID projectId,
      Map<String, Object> attributes);
}
