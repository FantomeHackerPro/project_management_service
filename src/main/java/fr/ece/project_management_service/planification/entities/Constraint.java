package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.ConstraintType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Contrainte de dates pesant sur une activité (PMS-PLAN-006, DB_MODEL.md §3.12).
 *
 * <p>La table est nommée {@code date_constraint} (et non {@code constraint}, mot réservé SQL). La
 * sémantique exacte des types est provisoire (OQ-006) ; {@code parameters} porte des réglages
 * libres (JSONB).
 */
@Getter
@Setter
@Entity
@Table(name = "date_constraint")
public class Constraint extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Column(name = "work_item_id", nullable = false, updatable = false)
  private UUID workItemId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private ConstraintType type;

  @Column(name = "constraint_date", nullable = false)
  private Instant constraintDate;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "parameters", columnDefinition = "jsonb")
  private Map<String, Object> parameters;
}
