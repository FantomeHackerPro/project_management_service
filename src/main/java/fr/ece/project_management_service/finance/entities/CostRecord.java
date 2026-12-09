package fr.ece.project_management_service.finance.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.CostCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Coût planifié ou réalisé rattaché à un projet (PMS-FIN-002/003, DB_MODEL.md §3.19).
 *
 * <p>Le coût peut référencer une activité (WBS) et/ou une ressource (facultatif) ; il est agrégé au
 * niveau projet. Le drapeau {@code planned} distingue les montants <strong>planifiés</strong> des
 * montants <strong>réalisés</strong> (historisation par enregistrement — PMS-FIN-002).
 */
@Getter
@Setter
@Entity
@Table(name = "cost_record")
public class CostRecord extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  /** Activité WBS concernée (facultatif). */
  @Column(name = "work_item_id")
  private UUID workItemId;

  /** Ressource concernée (facultatif). */
  @Column(name = "resource_id")
  private UUID resourceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "category", nullable = false, length = 64)
  private CostCategory category;

  @Column(name = "amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;

  /** {@code true} = montant planifié ; {@code false} = montant réalisé. */
  @Column(name = "planned", nullable = false)
  private boolean planned;

  @Column(name = "record_date", nullable = false)
  private LocalDate recordDate;

  @Column(name = "currency", nullable = false, length = 3)
  private String currency;

  /** Provenance du coût (saisie manuelle, import, …) — facultatif. */
  @Column(name = "source", length = 64)
  private String source;
}
