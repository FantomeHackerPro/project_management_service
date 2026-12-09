package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Donnée figée d'un élément de baseline (snapshot) — PMS-PLAN-010, DB_MODEL.md §3.14.
 *
 * <p>{@code frozenData} capture l'état planifié de l'élément WBS au moment de la création de la
 * baseline (nom, type, durée, dates, statut).
 */
@Getter
@Setter
@Entity
@Table(name = "baseline_item")
public class BaselineItem extends AbstractAuditedEntity {

  @Column(name = "baseline_id", nullable = false, updatable = false)
  private UUID baselineId;

  @Column(name = "work_item_id", nullable = false, updatable = false)
  private UUID workItemId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "frozen_data", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> frozenData;
}
