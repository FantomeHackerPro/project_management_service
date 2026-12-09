package fr.ece.project_management_service.ressource.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Affectation d'une ressource à une activité (PMS-RES-002, DB_MODEL.md §3.16).
 *
 * <p>L'affectation porte les unités de charge, une période optionnelle et un coût optionnel.
 */
@Getter
@Setter
@Entity
@Table(name = "resource_assignment")
public class ResourceAssignment extends AbstractAuditedEntity {

  @Column(name = "resource_id", nullable = false, updatable = false)
  private UUID resourceId;

  @Column(name = "work_item_id", nullable = false, updatable = false)
  private UUID workItemId;

  /** Unités de charge affectées (strictement positives). */
  @Column(name = "units", nullable = false, precision = 10, scale = 2)
  private BigDecimal units;

  @Column(name = "period_start")
  private Instant periodStart;

  @Column(name = "period_end")
  private Instant periodEnd;

  @Column(name = "cost", precision = 14, scale = 2)
  private BigDecimal cost;
}
