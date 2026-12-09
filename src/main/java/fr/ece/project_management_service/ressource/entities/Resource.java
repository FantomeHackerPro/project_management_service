package fr.ece.project_management_service.ressource.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.ResourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Ressource de projet (PMS-RES-001, DB_MODEL.md §3.15).
 *
 * <p>La ressource est rattachée au périmètre projet. La disponibilité est stockée en JSONB ; la
 * sémantique exacte des règles de charge/capacité reste à valider (OQ-007).
 */
@Getter
@Setter
@Entity
@Table(name = "resource")
public class Resource extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private ResourceType type;

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  /** Capacité de la ressource (unité de charge maximale). Peut être nulle si non renseignée. */
  @Column(name = "capacity", precision = 10, scale = 2)
  private BigDecimal capacity;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "availability", columnDefinition = "jsonb")
  private Map<String, Object> availability;

  @Column(name = "cost", precision = 14, scale = 2)
  private BigDecimal cost;

  /** Calendrier de portée ressource (facultatif — PMS-RES-003). */
  @Column(name = "calendar_id")
  private UUID calendarId;
}
