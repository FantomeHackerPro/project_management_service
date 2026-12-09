package fr.ece.project_management_service.integration.identity;

/**
 * Contrat d'accès à Identity Service (résolution d'identité + statut du compte ASPEN) — KCB-009 /
 * SEC-023.
 *
 * <p>Identity Service est la source de référence du profil et de l'état du compte ASPEN. Toute
 * indisponibilité, expiration de délai ou réponse invalide se traduit par un statut {@link
 * AspenAccountStatus#UNKNOWN} et donc un refus des opérations protégées (fail closed).
 *
 * <p>Contrat non finalisé (CON-008 / OQ-002) : deux implémentations coexistent — {@link
 * StubIdentityClient} (documenté) et {@link RestIdentityClient} (réel).
 */
public interface IdentityClient {

  /**
   * Résout le profil et le statut ASPEN d'un utilisateur.
   *
   * @param userId identifiant ASPEN de l'utilisateur
   * @return profil résolu, jamais {@code null} ; statut {@link AspenAccountStatus#UNKNOWN} si
   *     indéterminé
   */
  IdentityProfile resolve(String userId);

  /** Indique si le compte ASPEN autorise l'accès (statut {@link AspenAccountStatus#ACTIVE}). */
  default boolean isActive(String userId) {
    return resolve(userId).status().allowsAccess();
  }
}
