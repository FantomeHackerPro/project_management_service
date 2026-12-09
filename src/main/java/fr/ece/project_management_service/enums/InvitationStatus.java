package fr.ece.project_management_service.enums;

/**
 * Statut d'une invitation à rejoindre une organisation (table {@code organization_invitation}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-003 / OQ-005). À confirmer avec le module {@code
 * organisation}.
 */
public enum InvitationStatus {
  PENDING,
  ACCEPTED,
  DECLINED,
  EXPIRED
}
