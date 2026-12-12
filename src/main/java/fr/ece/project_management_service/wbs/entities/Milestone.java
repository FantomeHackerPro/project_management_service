package fr.ece.project_management_service.wbs.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Jalon d'un projet.
 *
 * <p>Modèle retenu : <strong>table dédiée</strong> plutôt qu'un élément WBS de durée nulle (modèle
 * à valider). Un jalon est daté et peut référencer l'élément WBS auquel il se rattache ({@code
 * workItemId}, nullable).
 */
@Getter
@Setter
@Entity
@Table(name = "milestone")
public class Milestone extends AbstractAuditedEntity {

  @Column(name = "project_id", nullable = false, updatable = false)
  private UUID projectId;

  /** Élément WBS de rattachement (facultatif). */
  @Column(name = "work_item_id")
  private UUID workItemId;

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  /** Date/échéance du jalon. */
  @Column(name = "date", nullable = false)
  private Instant date;
}
