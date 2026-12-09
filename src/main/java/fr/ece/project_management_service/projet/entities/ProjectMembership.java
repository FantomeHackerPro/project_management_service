package fr.ece.project_management_service.projet.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.MembershipStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Adhésion (et rôle) d'un utilisateur à un projet (PMS-PRJ-006).
 *
 * <p>Les adhésions projet sont <strong>distinctes</strong> des adhésions organisation (CON-003).
 * L'unicité {@code (project_id, user_id)} est garantie en base.
 */
@Getter
@Setter
@Entity
@Table(name = "project_membership")
public class ProjectMembership extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Column(name = "user_id", nullable = false, length = 255, updatable = false)
  private String userId;

  /** Rôle métier éventuel au sein du projet (chaîne libre — CON-003). */
  @Column(name = "role", length = 64)
  private String role;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private MembershipStatus status;
}
