package fr.ece.project_management_service.integration.identity;

/**
 * Profil d'identité applicative résolu auprès d'Identity Service (contrat non finalisé — OQ-002).
 *
 * @param userId identifiant ASPEN de l'utilisateur
 * @param status statut du compte ASPEN
 * @param displayName nom d'affichage (peut être {@code null})
 * @param email adresse de contact (peut être {@code null})
 */
public record IdentityProfile(
    String userId, AspenAccountStatus status, String displayName, String email) {

  /** Profil indéterminé : statut {@link AspenAccountStatus#UNKNOWN} (refus sécurisé). */
  public static IdentityProfile unknown(String userId) {
    return new IdentityProfile(userId, AspenAccountStatus.UNKNOWN, null, null);
  }
}
