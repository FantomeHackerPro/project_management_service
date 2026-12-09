package fr.ece.project_management_service.integration.security;

/**
 * Contrat d'accès à Security Service pour les décisions d'autorisation métier (SEC-018).
 *
 * <p>Un JWT valide ne vaut pas autorisation métier : les opérations protégées interrogent ce client
 * avant exécution. L'implémentation ne lève jamais d'exception vers l'appelant — toute
 * indisponibilité, expiration de délai ou réponse invalide se traduit par {@link
 * SecurityDecision#DENY} (SEC-019 / KCB-014).
 *
 * <p>Contrat non finalisé (CON-008 / OQ-002) : deux implémentations coexistent — {@link
 * StubSecurityDecisionClient} (documenté) et {@link RestSecurityDecisionClient} (réel).
 */
public interface SecurityDecisionClient {

  /**
   * Demande une décision contextualisée.
   *
   * @param request contexte métier exact de la décision
   * @return {@link SecurityDecision#ALLOW} ou {@link SecurityDecision#DENY} (jamais {@code null})
   */
  SecurityDecision decide(SecurityDecisionRequest request);
}
