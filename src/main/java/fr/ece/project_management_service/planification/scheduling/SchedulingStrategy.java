package fr.ece.project_management_service.planification.scheduling;

import fr.ece.project_management_service.enums.ConstraintType;
import fr.ece.project_management_service.enums.DependencyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Stratégie de calcul des dates de planification (PMS-PLAN-007/009).
 *
 * <p>Les algorithmes exacts ne sont pas spécifiés par le PRD (<strong>OQ-006</strong>) : cette
 * interface isole l'implémentation provisoire (par défaut {@code SimpleSchedulingStrategy}) afin de
 * pouvoir la remplacer sans impacter les services. La stratégie est une <strong>fonction
 * pure</strong> : elle ne persiste rien et ne lit aucune donnée (le provider lui fournit un {@link
 * Input}).
 *
 * <p>Convention provisoire : la durée d'une activité est exprimée en <strong>heures</strong>.
 */
public interface SchedulingStrategy {

  Outcome schedule(Input input);

  /**
   * Contexte d'entrée : activités du projet, dépendances et contraintes, instant de démarrage du
   * projet (borne basse de la propagation).
   */
  record Input(
      UUID projectId,
      Instant projectStart,
      List<Activity> activities,
      List<Dependency> dependencies,
      List<Constraint> constraints) {}

  /** Activité planifiable : identifiant WBS, durée en heures (nullable = 0) et dates courantes. */
  record Activity(
      UUID workItemId, BigDecimal durationHours, Instant plannedStart, Instant plannedEnd) {}

  /** Dépendance normalisée (prédécesseur → successeur) avec décalage en heures. */
  record Dependency(
      UUID predecessorId, UUID successorId, DependencyType type, BigDecimal lagHours) {}

  /** Contrainte de dates normalisée. */
  record Constraint(UUID workItemId, ConstraintType type, Instant constraintDate) {}

  /** Dates calculées pour une activité. */
  record Schedule(UUID workItemId, Instant plannedStart, Instant plannedEnd) {}

  /**
   * Résultat : dates de toutes les activités, chemin critique (identifiants WBS) et avertissements
   * (contraintes « au plus tard » non satisfaites).
   */
  record Outcome(List<Schedule> activities, List<UUID> criticalPath, List<String> warnings) {}
}
