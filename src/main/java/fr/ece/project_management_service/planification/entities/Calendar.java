package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.CalendarScope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Calendrier projet / équipe / ressource (PMS-PLAN-004, DB_MODEL.md §3.10).
 *
 * <p>Les règles de travail (jours/heures ouvrés) sont stockées dans {@code working_rules} (JSONB) ;
 * leur sémantique exacte reste à valider (OQ-006).
 */
@Getter
@Setter
@Entity
@Table(name = "calendar")
public class Calendar extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Enumerated(EnumType.STRING)
  @Column(name = "scope", nullable = false, length = 32)
  private CalendarScope scope;

  /** Référence équipe/ressource selon la portée (facultative). */
  @Column(name = "scope_ref_id")
  private UUID scopeRefId;

  @Column(name = "timezone", nullable = false, length = 64)
  private String timezone;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "working_rules", columnDefinition = "jsonb")
  private Map<String, Object> workingRules;
}
