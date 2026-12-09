package fr.ece.project_management_service.ressource.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Exception de surcharge explicitement confirmée et auditée (PMS-RES-006, DB_MODEL.md §3.17).
 *
 * <p>L'acceptation d'une surcharge dépend d'une permission et doit être traçable : cette entité
 * matérialise la confirmation (acteur + motif + période). Elle est elle-même auditée via le contrat
 * {@code AuditEventPublisher} (CON-004/CON-005).
 */
@Getter
@Setter
@Entity
@Table(name = "overload_exception")
public class OverloadException extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  @Column(name = "resource_id", nullable = false, updatable = false)
  private UUID resourceId;

  @Column(name = "period_start", nullable = false)
  private Instant periodStart;

  @Column(name = "period_end", nullable = false)
  private Instant periodEnd;

  /** Acteur ayant explicitement confirmé l'exception (identifiant externe ASPEN). */
  @Column(name = "confirmed_by_user_id", nullable = false, length = 255)
  private String confirmedByUserId;

  @Column(name = "reason", columnDefinition = "text")
  private String reason;
}
