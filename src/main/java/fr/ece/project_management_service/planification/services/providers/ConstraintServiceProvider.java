package fr.ece.project_management_service.planification.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.planification.dtos.request.ConstraintCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.ConstraintUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.ConstraintResponse;
import fr.ece.project_management_service.planification.entities.Constraint;
import fr.ece.project_management_service.planification.mapper.ConstraintMapper;
import fr.ece.project_management_service.planification.repository.ConstraintRepository;
import fr.ece.project_management_service.planification.services.ConstraintService;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ConstraintService} (PMS-PLAN-006). */
@Service
@Transactional
public class ConstraintServiceProvider implements ConstraintService {

  private static final Set<String> SORTABLE =
      Set.of("type", "constraintDate", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "PLANNING_CONSTRAINT";
  private static final String ACTION = "planning.constraint.manage";

  private final ConstraintRepository constraintRepository;
  private final PlanificationAuthorization authorization;
  private final ConstraintMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ConstraintServiceProvider(
      ConstraintRepository constraintRepository,
      PlanificationAuthorization authorization,
      ConstraintMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.constraintRepository = constraintRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public ConstraintResponse create(UUID projectId, ConstraintCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireWorkItem(projectId, request.workItemId());
    Constraint constraint = new Constraint();
    constraint.setProjectId(projectId);
    constraint.setWorkItemId(request.workItemId());
    constraint.setType(request.type());
    constraint.setConstraintDate(request.constraintDate());
    constraint.setParameters(request.parameters());
    constraint.setCreatedBy(actor);
    constraint.setUpdatedBy(actor);
    Constraint saved = constraintRepository.save(constraint);
    publish(actor, AuditAction.CREATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public ConstraintResponse get(UUID projectId, UUID constraintId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, constraintId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireConstraint(projectId, constraintId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ConstraintResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Constraint> result =
        constraintRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public ConstraintResponse update(
      UUID projectId, UUID constraintId, ConstraintUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, constraintId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Constraint constraint = authorization.requireConstraint(projectId, constraintId);
    constraint.setType(request.type());
    constraint.setConstraintDate(request.constraintDate());
    constraint.setParameters(request.parameters());
    constraint.setUpdatedBy(actor);
    Constraint saved = constraintRepository.save(constraint);
    publish(actor, AuditAction.UPDATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID constraintId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, constraintId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Constraint constraint = authorization.requireConstraint(projectId, constraintId);
    constraint.setDeletedAt(Instant.now());
    constraint.setUpdatedBy(actor);
    Constraint saved = constraintRepository.save(constraint);
    publish(actor, AuditAction.DELETE, saved, Map.of("type", saved.getType().name()));
  }

  private void publish(
      String actor, AuditAction action, Constraint constraint, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "CONSTRAINT",
            constraint.getId() == null ? null : constraint.getId().toString(),
            null,
            constraint.getProjectId(),
            summary));
  }
}
