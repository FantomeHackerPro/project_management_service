package fr.ece.project_management_service.enums;

/**
 * Action journalisée dans la piste d'audit (table {@code audit_record}, CON-005 / PMS §11).
 *
 * <p>Liste des opérations sensibles auditées, publiées par les modules {@code organisation} et
 * {@code projet} via le contrat {@code AuditEventPublisher} du module {@code audit}.
 */
public enum AuditAction {
  CREATE,
  UPDATE,
  DELETE,
  ARCHIVE,
  RESTORE,
  INVITE,
  ACCEPT_INVITATION,
  DECLINE_INVITATION,
  GRANT_PERMISSION,
  REVOKE_PERMISSION,
  ASSIGN,
  UNASSIGN
}
