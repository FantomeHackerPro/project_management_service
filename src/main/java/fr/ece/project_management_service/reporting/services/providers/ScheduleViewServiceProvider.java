package fr.ece.project_management_service.reporting.services.providers;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import fr.ece.project_management_service.execution.services.ProgressService;
import fr.ece.project_management_service.execution.services.VarianceService;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewRow;
import fr.ece.project_management_service.reporting.services.ReportingAuthorization;
import fr.ece.project_management_service.reporting.services.ScheduleViewService;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link ScheduleViewService} (PMS-REP-002/003).
 *
 * <p>La vue combine les données planifiées ({@code wbs}) et réelles ({@code execution}). Les
 * filtres (statut WBS, type) sont appliqués <strong>après</strong> la vérification d'accès et ne
 * portent que sur les activités du projet autorisé : ils ne peuvent pas élargir le périmètre
 * (PMS-REP-003).
 */
@Service
@Transactional(readOnly = true)
public class ScheduleViewServiceProvider implements ScheduleViewService {

  private static final String SCHEDULE_RESOURCE_TYPE = "REPORTING_SCHEDULE_VIEW";
  private static final String PROGRESS_RESOURCE_TYPE = "REPORTING_PROGRESS_VIEW";
  private static final String ACTION = "reporting.read";

  private final ReportingAuthorization authorization;
  private final WorkItemService workItemService;
  private final VarianceService varianceService;
  private final ProgressService progressService;

  public ScheduleViewServiceProvider(
      ReportingAuthorization authorization,
      WorkItemService workItemService,
      VarianceService varianceService,
      ProgressService progressService) {
    this.authorization = authorization;
    this.workItemService = workItemService;
    this.varianceService = varianceService;
    this.progressService = progressService;
  }

  @Override
  public ScheduleViewResponse scheduleView(
      UUID projectId, WorkItemStatus status, WorkItemType type) {
    authorization.requireAuthorized(ACTION, SCHEDULE_RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);

    Map<UUID, VarianceResponse> variancesById =
        varianceService.variances(projectId).stream()
            .collect(
                Collectors.toMap(
                    VarianceResponse::workItemId, Function.identity(), (first, ignored) -> first));

    List<ScheduleViewRow> rows =
        allWorkItems(projectId).stream()
            .filter(item -> status == null || item.status() == status)
            .filter(item -> type == null || item.type() == type)
            .map(item -> toRow(item, variancesById.get(item.id())))
            .toList();
    return new ScheduleViewResponse(projectId, rows.size(), rows);
  }

  @Override
  public List<ProgressResponse> progressView(UUID projectId) {
    authorization.requireAuthorized(ACTION, PROGRESS_RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    return progressService.projectProgress(projectId);
  }

  private ScheduleViewRow toRow(WorkItemResponse item, VarianceResponse variance) {
    return new ScheduleViewRow(
        item.id(),
        item.name(),
        item.type(),
        item.status(),
        item.parentId(),
        item.plannedStart(),
        item.plannedEnd(),
        variance == null ? null : variance.actualStart(),
        variance == null ? null : variance.actualEnd(),
        variance == null ? null : variance.progress(),
        variance == null ? null : variance.endVarianceDays());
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
