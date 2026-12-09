package fr.ece.project_management_service.projet.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.ProjectStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Projet rattaché à une organisation et à un créateur (PMS-PRJ-001).
 *
 * <p>Le créateur ({@code creator_user_id}) est un identifiant externe ASPEN, immuable : il est le
 * point d'ancrage de la règle « accès Owner créateur préservé » (CON-003 / PMS-PRJ-007). La colonne
 * {@code settings} (jsonb, DB_MODEL.md §3.5) est réservée et non mappée à ce stade.
 */
@Getter
@Setter
@Entity
@Table(name = "project")
public class Project extends AbstractAuditedEntity {

  /** Organisation de rattachement — FK interne, jamais de jointure interservices (PMS §9). */
  @Column(name = "organization_id", nullable = false, updatable = false)
  private UUID organizationId;

  /** Identifiant externe ASPEN du créateur (Owner du projet), immuable. */
  @Column(name = "creator_user_id", nullable = false, length = 255, updatable = false)
  private String creatorUserId;

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  @Column(name = "description", columnDefinition = "text")
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private ProjectStatus status;

  @Column(name = "start_date")
  private LocalDate startDate;

  @Column(name = "end_date")
  private LocalDate endDate;
}
