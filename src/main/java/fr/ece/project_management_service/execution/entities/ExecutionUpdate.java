package fr.ece.project_management_service.execution.entities;

import fr.ece.project_management_service.common.persistence.AbstractAuditedEntity;
import fr.ece.project_management_service.enums.ExecutionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Mise à jour d'avancement / exécution d'une activité (PMS-EXEC-001/002/004, DB_MODEL.md §3.20).
 *
 * <p>Porte uniquement des données <strong>réelles</strong> (progression, statut d'exécution, dates
 * réelles de début/fin), distinctes des données planifiées conservées par le module {@code wbs}
 * (CON-004). L'entité est <strong>historique</strong> : chaque mise à jour significative est
 * conservée (PMS-EXEC-004).
 */
@Getter
@Setter
@Entity
@Table(name = "execution_update")
public class ExecutionUpdate extends AbstractAuditedEntity {

  @Column(name = "work_item_id", nullable = false, updatable = false)
  private UUID workItemId;

  /** Progression réelle de l'activité, en pourcentage (0..100). */
  @Column(name = "progress", nullable = false, precision = 5, scale = 2)
  private BigDecimal progress;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private ExecutionStatus status;

  /** Date réelle de démarrage (distincte de la date planifiée). */
  @Column(name = "actual_start")
  private Instant actualStart;

  /** Date réelle de fin (distincte de la date planifiée). */
  @Column(name = "actual_end")
  private Instant actualEnd;

  @Column(name = "author_user_id", nullable = false, length = 255)
  private String authorUserId;
}
