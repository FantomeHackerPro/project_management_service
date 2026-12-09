package fr.ece.project_management_service.planification.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Exception de calendrier : période non ouvrée ou spécifique (PMS-PLAN-005, DB_MODEL.md §3.11).
 *
 * <p>{@code type} est une règle d'exception dont le vocabulaire n'est pas figé par le PRD (OQ-006)
 * : conservé en texte libre borné, sans énum inventée.
 */
@Getter
@Setter
@Entity
@Table(name = "calendar_exception")
public class CalendarException extends AbstractAuditedEntity {

  @Column(name = "calendar_id", nullable = false, updatable = false)
  private UUID calendarId;

  @Column(name = "period_start", nullable = false)
  private Instant periodStart;

  @Column(name = "period_end", nullable = false)
  private Instant periodEnd;

  @Column(name = "type", nullable = false, length = 32)
  private String type;
}
