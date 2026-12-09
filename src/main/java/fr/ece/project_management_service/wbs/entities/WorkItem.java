package fr.ece.project_management_service.wbs.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Élément de la structure de découpage (WBS) : activité, tâche, sous-tâche ou jalon
 * (PMS-WBS-001..005, DB_MODEL.md §3.7).
 *
 * <p>La hiérarchie est portée par {@code parentId} (auto-référence, {@code null} pour une racine).
 * L'absence de cycle est <strong>garantie applicativement</strong> (CON-004) : le provider refuse
 * toute opération qui transformeraient un élément en son propre ancêtre.
 */
@Getter
@Setter
@Entity
@Table(name = "work_item")
public class WorkItem extends AbstractAuditedEntity {

  /** Projet de rattachement — FK interne au PMS, jamais de jointure interservices (PMS §9). */
  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  /** Élément parent dans la hiérarchie WBS ; {@code null} pour une racine. */
  @Column(name = "parent_id")
  private UUID parentId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private WorkItemType type;

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  @Column(name = "description", columnDefinition = "text")
  private String description;

  /** Durée planifiée (unités à valider — OQ-005) ; nullable. */
  @Column(name = "duration", precision = 10, scale = 2)
  private BigDecimal duration;

  @Column(name = "planned_start")
  private Instant plannedStart;

  @Column(name = "planned_end")
  private Instant plannedEnd;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private WorkItemStatus status;

  /** Position de l'élément parmi ses frères (même parent) — PMS-WBS-005. */
  @Column(name = "sort_order", nullable = false)
  private int sortOrder;
}
