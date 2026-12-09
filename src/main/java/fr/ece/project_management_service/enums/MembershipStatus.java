package fr.ece.project_management_service.enums;

/**
 * Statut d'une adhésion à une organisation (table {@code organization_membership}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : cycle ajout / suspension / retrait
 * (PMS-ORG-005).
 */
public enum MembershipStatus {
  ACTIVE,
  SUSPENDED,
  REMOVED
}
