package fr.ece.project_management_service.execution.progress;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stratégie de calcul de la progression effective des activités parentes (PMS-EXEC-003).
 *
 * <p>La règle d'agrégation exacte n'est pas spécifiée par le PRD (<strong>OQ-009</strong>) : cette
 * interface isole l'implémentation provisoire (par défaut {@code DurationWeightedProgressStrategy})
 * afin de pouvoir la remplacer sans impacter les services. La stratégie est une <strong>fonction
 * pure</strong> : elle ne persiste rien et ne lit aucune donnée (le provider lui fournit un {@link
 * Input}).
 */
public interface ProgressStrategy {

  /** Calcule la progression effective de chaque activité. */
  Map<UUID, BigDecimal> computeEffectiveProgress(Input input);

  /**
   * Contexte d'entrée : arbre des activités du projet (identifiant, parent, durée planifiée en
   * heures et progression réelle propre).
   */
  record Input(List<Node> nodes) {}

  /** Activité normalisée pour le calcul de progression. */
  record Node(
      UUID workItemId, UUID parentId, BigDecimal plannedDurationHours, BigDecimal ownProgress) {}
}
