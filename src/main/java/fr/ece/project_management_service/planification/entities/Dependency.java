package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.DependencyType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Dépendance entre deux activités d'un même projet (FS/SS/FF/SF) — PMS-PLAN-002, DB_MODEL.md §3.9.
 *
 * <p>Les extrémités ({@code predecessorId}/{@code successorId}) référencent des éléments WBS du
 * projet. L'absence de cycle est <strong>garantie applicativement</strong> (CON-004) : le provider
 * refuse toute arête qui créerait un cycle.
 */
@Getter
@Setter
@Entity
@Table(name = "dependency")
public class Dependency extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Column(name = "predecessor_id", nullable = false, updatable = false)
  private UUID predecessorId;

  @Column(name = "successor_id", nullable = false, updatable = false)
  private UUID successorId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 2)
  private DependencyType type;

  /** Décalage (lead/lag) appliqué à la dépendance ; positif = retard (défaut 0). */
  @Column(name = "lag", nullable = false, precision = 10, scale = 2)
  private BigDecimal lag;
}
