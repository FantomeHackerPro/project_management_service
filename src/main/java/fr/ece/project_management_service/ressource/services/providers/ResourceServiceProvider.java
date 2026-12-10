package fr.ece.project_management_service.ressource.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.ResourceType;
import fr.ece.project_management_service.ressource.dtos.request.ResourceCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import fr.ece.project_management_service.ressource.mapper.ResourceMapper;
import fr.ece.project_management_service.ressource.repository.ResourceRepository;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import fr.ece.project_management_service.ressource.services.ResourceService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ResourceService} (PMS-RES-001/003). */
@Service
@Transactional
public class ResourceServiceProvider implements ResourceService {

  private static final Set<String> SORTABLE = Set.of("type", "name", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "RESOURCE";
  private static final String ACTION = "resource.manage";

  private final ResourceRepository resourceRepository;
  private final ResourceAuthorization authorization;
  private final ResourceMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ResourceServiceProvider(
      ResourceRepository resourceRepository,
      ResourceAuthorization authorization,
      ResourceMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.resourceRepository = resourceRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public ResourceResponse create(UUID projectId, ResourceCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireCalendar(projectId, request.calendarId());
    Resource resource = new Resource();
    resource.setProjectId(projectId);
    apply(
        resource,
        request.type(),
        request.name(),
        request.capacity(),
        request.availability(),
        request.cost(),
        request.calendarId());
    resource.setCreatedBy(actor);
    resource.setUpdatedBy(actor);
    Resource saved = resourceRepository.save(resource);
    publish(actor, AuditAction.CREATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public ResourceResponse get(UUID projectId, UUID resourceId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, resourceId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireResource(projectId, resourceId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ResourceResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Resource> result =
        resourceRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public ResourceResponse update(UUID projectId, UUID resourceId, ResourceUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, resourceId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireCalendar(projectId, request.calendarId());
    Resource resource = authorization.requireResource(projectId, resourceId);
    apply(
        resource,
        request.type(),
        request.name(),
        request.capacity(),
        request.availability(),
        request.cost(),
        request.calendarId());
    resource.setUpdatedBy(actor);
    Resource saved = resourceRepository.save(resource);
    publish(actor, AuditAction.UPDATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID resourceId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, resourceId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Resource resource = authorization.requireResource(projectId, resourceId);
    resource.setDeletedAt(Instant.now());
    resource.setUpdatedBy(actor);
    Resource saved = resourceRepository.save(resource);
    publish(actor, AuditAction.DELETE, saved, Map.of("type", saved.getType().name()));
  }

  private void apply(
      Resource resource,
      ResourceType type,
      String name,
      BigDecimal capacity,
      Map<String, Object> availability,
      BigDecimal cost,
      UUID calendarId) {
    resource.setType(type);
    resource.setName(name);
    resource.setCapacity(capacity);
    resource.setAvailability(availability);
    resource.setCost(cost);
    resource.setCalendarId(calendarId);
  }

  private void publish(
      String actor, AuditAction action, Resource resource, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "RESOURCE",
            resource.getId() == null ? null : resource.getId().toString(),
            null,
            resource.getProjectId(),
            summary));
  }
}
