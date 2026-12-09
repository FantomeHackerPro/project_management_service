package fr.ece.project_management_service.organisation.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.MembershipStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Adhésion d'un utilisateur à une organisation (PMS-ORG-005).
 *
 * <p>Les adhésions organisation sont <strong>distinctes</strong> des adhésions projet (CON-003).
 * L'unicité {@code (organization_id, user_id)} est garantie en base.
 */
@Getter
@Setter
@Entity
@Table(name = "organization_membership")
public class OrganizationMembership extends AbstractAuditedEntity {

  @Column(name = "organization_id", nullable = false)
  private UUID organizationId;

  @Column(name = "user_id", nullable = false, length = 255)
  private String userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private MembershipStatus status;

  @Column(name = "joined_at")
  private Instant joinedAt;
}
