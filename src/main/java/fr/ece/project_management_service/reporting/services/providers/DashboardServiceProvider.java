package fr.ece.project_management_service.reporting.services.providers;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.ExecutionStatus;
import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.execution.services.ProgressService;
import fr.ece.project_management_service.execution.services.VarianceService;
import fr.ece.project_management_service.finance.services.BudgetVarianceService;
import fr.ece.project_management_service.reporting.dtos.response.ProjectDashboardResponse;
import fr.ece.project_management_service.reporting.dtos.response.ProjectDashboardResponse.BudgetSummary;
import fr.ece.project_management_service.reporting.services.DashboardService;
import fr.ece.project_management_service.reporting.services.ReportingAuthorization;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link DashboardService} (PMS-REP-001).
 *
 * <p>Agrège, en <strong>lecture seule</strong>, des données exposées par les contrats inter-modules
 * — structure WBS ({@code wbs}), avancement ({@code execution}) et écart budgétaire ({@code
 * finance}) — sans jamais accéder à leurs repositories (ARC-012). Les indicateurs sont calculés
 * pour le seul projet dont l'accès vient d'être vérifié.
 */
@Service
@Transactional(readOnly = true)
public class DashboardServiceProvider implements DashboardService {

  private static final String RESOURCE_TYPE = "REPORTING_DASHBOARD";
  private static final String ACTION = "reporting.read";

  private final ReportingAuthorization authorization;
  private final WorkItemService workItemService;
  private final ProgressService progressService;
  private final VarianceService varianceService;
  private final BudgetVarianceService budgetVarianceService;

  public DashboardServiceProvider(
      ReportingAuthorization authorization,
      WorkItemService workItemService,
      ProgressService progressService,
      VarianceService varianceService,
      BudgetVarianceService budgetVarianceService) {
    this.authorization = authorization;
    this.workItemService = workItemService;
    this.progressService = progressService;
    this.varianceService = varianceService;
    this.budgetVarianceService = budgetVarianceService;
  }

  @Override
  public ProjectDashboardResponse projectDashboard(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);

    List<WorkItemResponse> workItems = allWorkItems(projectId);
    Map<String, Long> byStatus =
        workItems.stream()
            .collect(
                Collectors.groupingBy(
                    item -> item.status().name(), LinkedHashMap::new, Collectors.counting()));

    List<ProgressResponse> progress = progressService.projectProgress(projectId);
    int startedWorkItems =
        (int)
            progress.stream()
                .filter(p -> p.status() != null && p.status() != ExecutionStatus.TODO)
                .count();
    int completedWorkItems =
        (int) progress.stream().filter(p -> p.status() == ExecutionStatus.DONE).count();

    int lateWorkItems =
        (int)
            varianceService.variances(projectId).stream()
                .filter(v -> v.endVarianceDays() != null && v.endVarianceDays() > 0)
                .count();

    List<BudgetSummary> budget =
        budgetVarianceService.computeVariance(projectId).stream()
            .map(
                b ->
                    new BudgetSummary(
                        b.currency(), b.budgetTotal(), b.actualCostTotal(), b.variance()))
            .toList();

    return new ProjectDashboardResponse(
        projectId,
        workItems.size(),
        byStatus,
        overallProgress(progress),
        completedWorkItems,
        startedWorkItems,
        lateWorkItems,
        budget);
  }

  /**
   * Avancement global : moyenne des niveaux racines (activités sans parent) ; 0 s'il n'existe
   * aucune racine. Les niveaux racines portent déjà un avancement effectif calculé (règle hybride,
   * PMS-EXEC-003).
   */
  private BigDecimal overallProgress(List<ProgressResponse> progress) {
    List<BigDecimal> roots =
        progress.stream()
            .filter(p -> p.parentId() == null && p.progress() != null)
            .map(ProgressResponse::progress)
            .toList();
    if (roots.isEmpty()) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    BigDecimal sum = roots.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    return sum.divide(BigDecimal.valueOf(roots.size()), 2, RoundingMode.HALF_UP);
  }

  private List<WorkItemResponse> allWorkItems(UUID projectId) {
    List<WorkItemResponse> all = new ArrayList<>();
    int page = 0;
    while (true) {
      PageResponse<WorkItemResponse> chunk =
          workItemService.list(projectId, page, PagingSupport.MAX_PAGE_SIZE, null);
      all.addAll(chunk.content());
      if (chunk.last() || chunk.content().isEmpty()) {
        break;
      }
      page++;
    }
    return all;
  }
}
