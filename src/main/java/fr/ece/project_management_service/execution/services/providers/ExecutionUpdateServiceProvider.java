package fr.ece.project_management_service.execution.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.ExecutionStatus;
import fr.ece.project_management_service.execution.dtos.request.ExecutionUpdateCreateRequest;
import fr.ece.project_management_service.execution.dtos.response.ExecutionUpdateResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import fr.ece.project_management_service.execution.mapper.ExecutionUpdateMapper;
import fr.ece.project_management_service.execution.repository.ExecutionUpdateRepository;
import fr.ece.project_management_service.execution.services.ExecutionAuthorization;
import fr.ece.project_management_service.execution.services.ExecutionUpdateService;
import fr.ece.project_management_service.execution.status.ExecutionStatusTransitions;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ExecutionUpdateService} (PMS-EXEC-001/002/004). */
@Service
@Transactional
public class ExecutionUpdateServiceProvider implements ExecutionUpdateService {

  private static final Set<String> SORTABLE = Set.of("progress", "status", "createdAt");
  private static final String RESOURCE_TYPE = "EXECUTION_UPDATE";
  private static final String ACTION = "execution.update.create";

  private final ExecutionUpdateRepository repository;
  private final ExecutionAuthorization authorization;
  private final ExecutionUpdateMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ExecutionUpdateServiceProvider(
      ExecutionUpdateRepository repository,
      ExecutionAuthorization authorization,
      ExecutionUpdateMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.repository = repository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public ExecutionUpdateResponse create(UUID projectId, ExecutionUpdateCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    // Cloisonnement projet : 404 si l'activité appartient à un autre projet (anti-IDOR).
    authorization.requireWorkItem(projectId, request.workItemId());
    if (request.actualStart() != null
        && request.actualEnd() != null
        && request.actualEnd().isBefore(request.actualStart())) {
      throw new BusinessRuleViolationException("La fin réelle ne peut précéder le début réel.");
    }
    ExecutionStatus from =
        repository
            .findFirstByWorkItemIdAndDeletedAtIsNullOrderByCreatedAtDesc(request.workItemId())
            .map(ExecutionUpdate::getStatus)
            .orElse(null);
    ExecutionStatusTransitions.requireTransition(from, request.status());

    ExecutionUpdate update = new ExecutionUpdate();
    update.setWorkItemId(request.workItemId());
    update.setProgress(request.progress());
    update.setStatus(request.status());
    update.setActualStart(request.actualStart());
    update.setActualEnd(request.actualEnd());
    update.setAuthorUserId(actor);
    update.setCreatedBy(actor);
    update.setUpdatedBy(actor);
    ExecutionUpdate saved = repository.save(update);
    publish(actor, projectId, saved);
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ExecutionUpdateResponse> list(
      UUID projectId, UUID workItemId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable =
        PagingSupport.toPageable(page, size, sort == null ? "createdAt,desc" : sort, SORTABLE);
    Page<ExecutionUpdate> result;
    if (workItemId != null) {
      authorization.requireWorkItem(projectId, workItemId);
      result = repository.findByWorkItemIdAndDeletedAtIsNull(workItemId, pageable);
    } else {
      List<UUID> ids =
          authorization.allWorkItems(projectId).stream().map(WorkItemResponse::id).toList();
      result =
          ids.isEmpty()
              ? Page.empty(pageable)
              : repository.findByWorkItemIdInAndDeletedAtIsNull(ids, pageable);
    }
    return PageResponse.from(result, mapper::toResponse);
  }

  private void publish(String actor, UUID projectId, ExecutionUpdate update) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            AuditAction.UPDATE,
            "EXECUTION_UPDATE",
            update.getId() == null ? null : update.getId().toString(),
            null,
            projectId,
            Map.of(
                "workItemId", update.getWorkItemId().toString(),
                "status", update.getStatus().name(),
                "progress", update.getProgress().toPlainString())));
  }
}
