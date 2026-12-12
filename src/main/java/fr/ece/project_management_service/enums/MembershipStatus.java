package fr.ece.project_management_service.enums;

/**
 * Statut d'une adhésion à une organisation (table {@code organization_membership}).
 *
 * <p>Valeurs <strong>provisoires</strong> : cycle ajout / suspension / retrait.
 */
public enum MembershipStatus {
  ACTIVE,
  SUSPENDED,
  REMOVED
}
