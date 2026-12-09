package fr.ece.project_management_service.audit.entities;

import fr.ece.project_management_service.enums.AuditAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Entrée de la piste d'audit (table {@code audit_record}, DB_MODEL.md §3.21, CON-005).
 *
 * <p>La table est <strong>append-only</strong> : elle ne porte que la colonne technique {@code
 * created_at} (pas de {@code updated_at}/{@code version}/{@code deleted_at}) et n'étend donc pas
 * {@code AbstractAuditedEntity}. Aucun secret ni jeton n'est stocké dans {@code change_summary}
 * (SEC-014).
 */
@Getter
@Setter
@Entity
@Table(name = "audit_record")
public class AuditRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  /** Identifiant externe ASPEN de l'acteur à l'origine de l'opération (sans FK). */
  @Column(name = "actor_user_id", nullable = false, length = 255)
  private String actorUserId;

  @Enumerated(EnumType.STRING)
  @Column(name = "action", nullable = false, length = 64)
  private AuditAction action;

  @Column(name = "resource_type", nullable = false, length = 64)
  private String resourceType;

  @Column(name = "resource_id", length = 64)
  private String resourceId;

  /** Portée organisation (facultative, sans FK — PAS de jointure interservices, PMS §9). */
  @Column(name = "organization_id")
  private UUID organizationId;

  /** Portée projet (facultative, sans FK). */
  @Column(name = "project_id")
  private UUID projectId;

  /** Identifiant de corrélation de la requête (BP-036). */
  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  /** Résumé des changements, sans secret/token (SEC-014). */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "change_summary", columnDefinition = "jsonb")
  private Map<String, Object> changeSummary;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @PrePersist
  void prePersist() {
    Instant now = Instant.now();
    if (occurredAt == null) {
      occurredAt = now;
    }
    if (createdAt == null) {
      createdAt = now;
    }
  }
}
