package fr.ece.project_management_service.ressource.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceAssignmentResponse;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import fr.ece.project_management_service.ressource.mapper.ResourceAssignmentMapper;
import fr.ece.project_management_service.ressource.repository.ResourceAssignmentRepository;
import fr.ece.project_management_service.ressource.services.ResourceAssignmentService;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ResourceAssignmentService} (PMS-RES-002). */
@Service
@Transactional
public class ResourceAssignmentServiceProvider implements ResourceAssignmentService {

  private static final Set<String> SORTABLE =
      Set.of("units", "periodStart", "periodEnd", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "RESOURCE_ASSIGNMENT";
  private static final String ACTION = "resource.assignment.manage";

  private final ResourceAssignmentRepository assignmentRepository;
  private final ResourceAuthorization authorization;
  private final ResourceAssignmentMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ResourceAssignmentServiceProvider(
      ResourceAssignmentRepository assignmentRepository,
      ResourceAuthorization authorization,
      ResourceAssignmentMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.assignmentRepository = assignmentRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public ResourceAssignmentResponse create(
      UUID projectId, UUID resourceId, ResourceAssignmentCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireResource(projectId, resourceId);
    authorization.requireWorkItem(projectId, request.workItemId());
    requireValidPeriod(request.periodStart(), request.periodEnd());
    ResourceAssignment assignment = new ResourceAssignment();
    assignment.setResourceId(resourceId);
    assignment.setWorkItemId(request.workItemId());
    assignment.setUnits(request.units());
    assignment.setPeriodStart(request.periodStart());
    assignment.setPeriodEnd(request.periodEnd());
    assignment.setCost(request.cost());
    assignment.setCreatedBy(actor);
    assignment.setUpdatedBy(actor);
    ResourceAssignment saved = assignmentRepository.save(assignment);
    publish(actor, AuditAction.ASSIGN, projectId, saved);
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public ResourceAssignmentResponse get(UUID projectId, UUID resourceId, UUID assignmentId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, assignmentId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    authorization.requireResource(projectId, resourceId);
    return mapper.toResponse(authorization.requireAssignment(resourceId, assignmentId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ResourceAssignmentResponse> list(
      UUID projectId, UUID resourceId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    authorization.requireResource(projectId, resourceId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<ResourceAssignment> result =
        assignmentRepository.findByResourceIdAndDeletedAtIsNull(resourceId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public ResourceAssignmentResponse update(
      UUID projectId, UUID resourceId, UUID assignmentId, ResourceAssignmentUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, assignmentId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireResource(projectId, resourceId);
    requireValidPeriod(request.periodStart(), request.periodEnd());
    ResourceAssignment assignment = authorization.requireAssignment(resourceId, assignmentId);
    assignment.setUnits(request.units());
    assignment.setPeriodStart(request.periodStart());
    assignment.setPeriodEnd(request.periodEnd());
    assignment.setCost(request.cost());
    assignment.setUpdatedBy(actor);
    ResourceAssignment saved = assignmentRepository.save(assignment);
    publish(actor, AuditAction.UPDATE, projectId, saved);
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID resourceId, UUID assignmentId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, assignmentId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireResource(projectId, resourceId);
    ResourceAssignment assignment = authorization.requireAssignment(resourceId, assignmentId);
    assignment.setDeletedAt(Instant.now());
    assignment.setUpdatedBy(actor);
    ResourceAssignment saved = assignmentRepository.save(assignment);
    publish(actor, AuditAction.UNASSIGN, projectId, saved);
  }

  private void requireValidPeriod(Instant periodStart, Instant periodEnd) {
    if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
      throw new BusinessRuleViolationException(
          "La fin de période ne peut précéder le début de période.");
    }
  }

  private void publish(
      String actor, AuditAction action, UUID projectId, ResourceAssignment assignment) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "RESOURCE_ASSIGNMENT",
            assignment.getId() == null ? null : assignment.getId().toString(),
            null,
            projectId,
            Map.of("resourceId", assignment.getResourceId().toString())));
  }
}
