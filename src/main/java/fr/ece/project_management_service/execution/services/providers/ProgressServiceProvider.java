package fr.ece.project_management_service.execution.services.providers;

import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import fr.ece.project_management_service.execution.progress.ProgressStrategy;
import fr.ece.project_management_service.execution.repository.ExecutionUpdateRepository;
import fr.ece.project_management_service.execution.services.ExecutionAuthorization;
import fr.ece.project_management_service.execution.services.ProgressService;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ProgressService} (PMS-EXEC-003). */
@Service
@Transactional(readOnly = true)
public class ProgressServiceProvider implements ProgressService {

  private static final String RESOURCE_TYPE = "EXECUTION_PROGRESS";
  private static final String ACTION = "execution.progress.read";

  private final ExecutionAuthorization authorization;
  private final ExecutionUpdateRepository repository;
  private final ProgressStrategy progressStrategy;

  public ProgressServiceProvider(
      ExecutionAuthorization authorization,
      ExecutionUpdateRepository repository,
      ProgressStrategy progressStrategy) {
    this.authorization = authorization;
    this.repository = repository;
    this.progressStrategy = progressStrategy;
  }

  @Override
  public List<ProgressResponse> projectProgress(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    List<WorkItemResponse> workItems = authorization.allWorkItems(projectId);
    Map<UUID, ExecutionUpdate> latest = latestByWorkItem(workItems);
    Set<UUID> parentIds = new HashSet<>();
    for (WorkItemResponse item : workItems) {
      if (item.parentId() != null) {
        parentIds.add(item.parentId());
      }
    }

    List<ProgressStrategy.Node> nodes = new ArrayList<>();
    for (WorkItemResponse item : workItems) {
      ExecutionUpdate update = latest.get(item.id());
      nodes.add(
          new ProgressStrategy.Node(
              item.id(),
              item.parentId(),
              item.duration(),
              update == null ? null : update.getProgress()));
    }
    Map<UUID, BigDecimal> effective =
        progressStrategy.computeEffectiveProgress(new ProgressStrategy.Input(nodes));

    List<ProgressResponse> result = new ArrayList<>();
    for (WorkItemResponse item : workItems) {
      ExecutionUpdate update = latest.get(item.id());
      result.add(
          new ProgressResponse(
              item.id(),
              item.name(),
              item.parentId(),
              update == null ? null : update.getProgress(),
              effective.get(item.id()),
              update == null ? null : update.getStatus(),
              parentIds.contains(item.id())));
    }
    return result;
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
