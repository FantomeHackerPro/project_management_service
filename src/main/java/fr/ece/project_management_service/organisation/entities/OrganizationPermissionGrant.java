package fr.ece.project_management_service.organisation.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Permission explicite attribuée par l'Owner à un Admin (PMS-ORG-006).
 *
 * <p>Aucun droit n'est accordé implicitement : un Admin ne dispose que des codes de permission
 * présents dans cette table (CON-003). La liste exacte des codes est provisoire (OQ-001).
 */
@Getter
@Setter
@Entity
@Table(name = "organization_permission_grant")
public class OrganizationPermissionGrant extends AbstractAuditedEntity {

  @Column(name = "organization_id", nullable = false)
  private UUID organizationId;

  @Column(name = "admin_user_id", nullable = false, length = 255)
  private String adminUserId;

  @Column(name = "permission_code", nullable = false, length = 100)
  private String permissionCode;

  @Column(name = "granted_by_user_id", nullable = false, length = 255)
  private String grantedByUserId;
}
