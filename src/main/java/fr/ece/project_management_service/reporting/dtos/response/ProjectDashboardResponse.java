package fr.ece.project_management_service.reporting.dtos.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Indicateurs de synthèse d'un projet (PMS-REP-001).
 *
 * <p>Agrégation en <strong>lecture seule</strong> respectant le périmètre d'accès : l'acteur doit
 * avoir accès au projet (contrat {@code ProjectService}). Les indicateurs combinent la structure
 * WBS, l'avancement effectif (module {@code execution}) et l'écart budgétaire (module {@code
 * finance}).
 *
 * @param projectId projet concerné
 * @param totalWorkItems nombre d'activités du projet
 * @param workItemsByStatus répartition des activités par statut WBS
 * @param overallProgress avancement global du projet (moyenne des niveaux racines, 0 si aucun)
 * @param completedWorkItems activités terminées (statut d'exécution {@code DONE})
 * @param startedWorkItems activités démarrées (statut d'exécution ≠ {@code TODO})
 * @param lateWorkItems activités en retard (fin réelle postérieure à la fin planifiée)
 * @param budget écart budget/réel agrégé par devise (vide si aucune donnée financière)
 */
public record ProjectDashboardResponse(
    UUID projectId,
    int totalWorkItems,
    Map<String, Long> workItemsByStatus,
    BigDecimal overallProgress,
    int completedWorkItems,
    int startedWorkItems,
    int lateWorkItems,
    List<BudgetSummary> budget) {

  /**
   * Synthèse budgétaire d'une devise.
   *
   * @param currency code devise ISO 4217
   * @param budgetTotal total des enveloppes budgétaires
   * @param actualCostTotal consommation réelle
   * @param variance écart {@code budgetTotal − actualCostTotal}
   */
  public record BudgetSummary(
      String currency, BigDecimal budgetTotal, BigDecimal actualCostTotal, BigDecimal variance) {}
}
