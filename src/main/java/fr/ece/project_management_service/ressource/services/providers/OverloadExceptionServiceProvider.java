package fr.ece.project_management_service.ressource.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.ressource.dtos.request.OverloadExceptionCreateRequest;
import fr.ece.project_management_service.ressource.dtos.response.OverloadExceptionResponse;
import fr.ece.project_management_service.ressource.entities.OverloadException;
import fr.ece.project_management_service.ressource.mapper.OverloadExceptionMapper;
import fr.ece.project_management_service.ressource.repository.OverloadExceptionRepository;
import fr.ece.project_management_service.ressource.services.OverloadExceptionService;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link OverloadExceptionService} (PMS-RES-006). */
@Service
@Transactional
public class OverloadExceptionServiceProvider implements OverloadExceptionService {

  private static final Set<String> SORTABLE =
      Set.of("periodStart", "periodEnd", "confirmedByUserId", "createdAt");
  private static final String RESOURCE_TYPE = "RESOURCE_OVERLOAD_EXCEPTION";
  private static final String ACTION = "resource.overload.approve";

  private final OverloadExceptionRepository overloadExceptionRepository;
  private final ResourceAuthorization authorization;
  private final OverloadExceptionMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public OverloadExceptionServiceProvider(
      OverloadExceptionRepository overloadExceptionRepository,
      ResourceAuthorization authorization,
      OverloadExceptionMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.overloadExceptionRepository = overloadExceptionRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public OverloadExceptionResponse create(UUID projectId, OverloadExceptionCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireOverloadPermission(projectId);
    String actor = authorization.actorId();
    authorization.requireResource(projectId, request.resourceId());
    if (request.periodEnd().isBefore(request.periodStart())) {
      throw new BusinessRuleViolationException(
          "La fin de période ne peut précéder le début de période.");
    }
    OverloadException exception = new OverloadException();
    exception.setProjectId(projectId);
    exception.setResourceId(request.resourceId());
    exception.setPeriodStart(request.periodStart());
    exception.setPeriodEnd(request.periodEnd());
    exception.setConfirmedByUserId(actor);
    exception.setReason(request.reason());
    exception.setCreatedBy(actor);
    exception.setUpdatedBy(actor);
    OverloadException saved = overloadExceptionRepository.save(exception);
    publish(actor, saved);
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public OverloadExceptionResponse get(UUID projectId, UUID exceptionId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, exceptionId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireOverloadException(projectId, exceptionId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OverloadExceptionResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<OverloadException> result =
        overloadExceptionRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  private void publish(String actor, OverloadException exception) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            AuditAction.CREATE,
            "OVERLOAD_EXCEPTION",
            exception.getId() == null ? null : exception.getId().toString(),
            null,
            exception.getProjectId(),
            Map.of("resourceId", exception.getResourceId().toString())));
  }
}
