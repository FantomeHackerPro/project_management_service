package fr.ece.project_management_service.execution.services.providers;

import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import fr.ece.project_management_service.execution.repository.ExecutionUpdateRepository;
import fr.ece.project_management_service.execution.services.ExecutionAuthorization;
import fr.ece.project_management_service.execution.services.VarianceService;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link VarianceService} (PMS-EXEC-005).
 *
 * <p>Compare les dates planifiées ({@code wbs}) aux dates réelles de la dernière mise à jour
 * d'exécution. Les écarts sont exprimés en jours ; une valeur positive signale un décalage « en
 * retard » (ou une durée plus longue que prévu).
 */
@Service
@Transactional(readOnly = true)
public class VarianceServiceProvider implements VarianceService {

  private static final String RESOURCE_TYPE = "EXECUTION_VARIANCE";
  private static final String ACTION = "execution.variance.read";

  private final ExecutionAuthorization authorization;
  private final ExecutionUpdateRepository repository;

  public VarianceServiceProvider(
      ExecutionAuthorization authorization, ExecutionUpdateRepository repository) {
    this.authorization = authorization;
    this.repository = repository;
  }

  @Override
  public List<VarianceResponse> variances(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    List<WorkItemResponse> workItems = authorization.allWorkItems(projectId);
    Map<UUID, ExecutionUpdate> latest = latestByWorkItem(workItems);

    List<VarianceResponse> result = new ArrayList<>();
    for (WorkItemResponse item : workItems) {
      ExecutionUpdate update = latest.get(item.id());
      Instant actualStart = update == null ? null : update.getActualStart();
      Instant actualEnd = update == null ? null : update.getActualEnd();
      result.add(
          new VarianceResponse(
              item.id(),
              item.name(),
              item.plannedStart(),
              item.plannedEnd(),
              actualStart,
              actualEnd,
              daysBetween(item.plannedStart(), actualStart),
              daysBetween(item.plannedEnd(), actualEnd),
              durationVariance(item.plannedStart(), item.plannedEnd(), actualStart, actualEnd),
              update == null ? null : update.getStatus(),
              update == null ? null : update.getProgress()));
    }
    return result;
  }

  private Long daysBetween(Instant planned, Instant actual) {
    if (planned == null || actual == null) {
      return null;
    }
    return ChronoUnit.DAYS.between(planned, actual);
  }

  private Long durationVariance(
      Instant plannedStart, Instant plannedEnd, Instant actualStart, Instant actualEnd) {
    if (plannedStart == null || plannedEnd == null || actualStart == null || actualEnd == null) {
      return null;
    }
    long plannedDays = ChronoUnit.DAYS.between(plannedStart, plannedEnd);
    long actualDays = ChronoUnit.DAYS.between(actualStart, actualEnd);
    return actualDays - plannedDays;
  }

  /** Conserve, pour chaque activité, la mise à jour la plus récente (par date de création). */
  private Map<UUID, ExecutionUpdate> latestByWorkItem(List<WorkItemResponse> workItems) {
    List<UUID> ids = workItems.stream().map(WorkItemResponse::id).toList();
    Map<UUID, ExecutionUpdate> latest = new HashMap<>();
    if (ids.isEmpty()) {
      return latest;
    }
    for (ExecutionUpdate update : repository.findByWorkItemIdInAndDeletedAtIsNull(ids)) {
      ExecutionUpdate current = latest.get(update.getWorkItemId());
      if (current == null
          || (update.getCreatedAt() != null
              && (current.getCreatedAt() == null
                  || update.getCreatedAt().isAfter(current.getCreatedAt())))) {
        latest.put(update.getWorkItemId(), update);
      }
    }
    return latest;
  }
}
