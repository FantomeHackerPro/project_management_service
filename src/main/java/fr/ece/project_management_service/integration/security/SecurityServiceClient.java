package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.common.exception.AuthorizationUnavailableException;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;

/**
 * Contrat d'accès à Security Service pour les décisions d'autorisation métier (SEC-INT-F-001 /
 * SEC-INT-NF-005).
 *
 * <p>Un JWT valide ne vaut pas autorisation métier : les opérations protégées interrogent ce client
 * avant exécution.
 *
 * <p><strong>Contrat d'interprétation (PRD §11)</strong> : la méthode renvoie {@link
 * Decision#ALLOW} ou {@link Decision#DENY} lorsque le Security Service a rendu une décision
 * exploitable, et lève {@link AuthorizationUnavailableException} dans tous les autres cas (réponse
 * invalide, 400/401/403/ 404/429/5xx, timeout, erreur réseau). Aucun repli permissif n'existe : une
 * exception interrompt l'opération protégée (fail closed, SEC-INT-F-008 / NF-001).
 *
 * <p>Le contrat REST/JSON implémenté est celui du PRD §6 (route {@code POST
 * /api/v1/authorization/decisions}). Deux implémentations coexistent : {@link
 * StubSecurityServiceClient} (documentée, sans appel réseau) et {@link RestSecurityServiceClient}
 * (réelle, transmission du JWT utilisateur).
 */
public interface SecurityServiceClient {

  /**
   * Demande une décision d'autorisation pour la demande fournie.
   *
   * @param request demande construite à partir des données métier du PMS
   * @return {@link Decision#ALLOW} ou {@link Decision#DENY} (jamais {@code null})
   * @throws AuthorizationUnavailableException si aucune décision exploitable n'a pu être obtenue
   */
  Decision decide(AuthorizationDecisionRequest request);
}
