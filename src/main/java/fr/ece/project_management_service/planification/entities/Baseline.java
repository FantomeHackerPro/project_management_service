package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.BaselineStatus;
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
 * Baseline de planification approuvée (PMS-PLAN-010, DB_MODEL.md §3.13).
 *
 * <p>Plusieurs baselines peuvent être approuvées pour un même projet (CON-004). Le libellé de
 * version est unique par projet.
 */
@Getter
@Setter
@Entity
@Table(name = "baseline")
public class Baseline extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Column(name = "version_label", nullable = false, length = 64)
  private String versionLabel;

  @Column(name = "reference_date", nullable = false)
  private Instant referenceDate;

  @Column(name = "author_user_id", nullable = false, length = 255)
  private String authorUserId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private BaselineStatus status;
}
