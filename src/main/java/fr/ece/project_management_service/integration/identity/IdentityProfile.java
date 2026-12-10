package fr.ece.project_management_service.integration.identity;

/**
 * Profil d'identité applicative résolu auprès d'Identity Service (contrat non finalisé — OQ-002).
 *
 * @param userId identifiant Keycloak (claim {@code sub}) ayant servi à la résolution
 * @param userIdentityId identifiant métier ASPEN ({@code user_identity.id}) résolu par Identity ;
 *     {@code null} si le contrat ne l'expose pas encore (OQ-B / OQ-C)
 * @param status statut du compte ASPEN
 * @param displayName nom d'affichage (peut être {@code null})
 * @param email adresse de contact (peut être {@code null})
 */
public record IdentityProfile(
    String userId,
    String userIdentityId,
    AspenAccountStatus status,
    String displayName,
    String email) {

  /** Profil indéterminé : statut {@link AspenAccountStatus#UNKNOWN} (refus sécurisé). */
  public static IdentityProfile unknown(String userId) {
    return new IdentityProfile(userId, null, AspenAccountStatus.UNKNOWN, null, null);
  }
}
