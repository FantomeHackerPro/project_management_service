package fr.ece.project_management_service.organisation.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.enums.OrganizationStatus;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationCreateRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.mapper.OrganizationMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import fr.ece.project_management_service.organisation.services.OrganizationService;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link OrganizationService} (PMS-ORG-001/002). */
@Service
@Transactional
public class OrganizationServiceProvider implements OrganizationService {

  private static final Set<String> SORTABLE = Set.of("name", "status", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "ORGANIZATION";

  private final OrganizationRepository organizationRepository;
  private final OrganizationAuthorization authorization;
  private final OrganizationMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public OrganizationServiceProvider(
      OrganizationRepository organizationRepository,
      OrganizationAuthorization authorization,
      OrganizationMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.organizationRepository = organizationRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public OrganizationResponse create(OrganizationCreateRequest request) {
    authorization.requireAuthorized("organization.create", RESOURCE_TYPE, null, null);
    String actor = authorization.actorId();
    Organization organization = new Organization();
    organization.setName(request.name());
    organization.setDescription(request.description());
    organization.setStatus(OrganizationStatus.ACTIVE);
    organization.setOwnerUserId(actor);
    organization.setCreatedBy(actor);
    organization.setUpdatedBy(actor);
    Organization saved = organizationRepository.save(organization);
    publish(actor, AuditAction.CREATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public OrganizationResponse get(UUID organizationId) {
    authorization.requireAuthorized(
        "organization.read", RESOURCE_TYPE, organizationId.toString(), organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    authorization.requireViewable(organization, authorization.actorId());
    return mapper.toResponse(organization);
  }

  @Override
  public OrganizationResponse update(UUID organizationId, OrganizationUpdateRequest request) {
    authorization.requireAuthorized(
        "organization.update", RESOURCE_TYPE, organizationId.toString(), organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_ORGANIZATION);
    organization.setName(request.name());
    organization.setDescription(request.description());
    organization.setStatus(request.status());
    organization.setUpdatedBy(actor);
    Organization saved = organizationRepository.save(organization);
    publish(
        actor,
        AuditAction.UPDATE,
        saved,
        Map.of("name", saved.getName(), "status", saved.getStatus().name()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OrganizationResponse> listVisible(Integer page, Integer size, String sort) {
    authorization.requireAuthorized("organization.read", RESOURCE_TYPE, null, null);
    String actor = authorization.actorId();
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Organization> result =
        organizationRepository.findVisibleToActor(actor, MembershipStatus.ACTIVE, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean isOwner(UUID organizationId, String userId) {
    return organizationRepository
        .findByIdAndDeletedAtIsNull(organizationId)
        .map(organization -> organization.getOwnerUserId().equals(userId))
        .orElse(false);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean isActiveMember(UUID organizationId, String userId) {
    return authorization.isActiveMember(organizationId, userId);
  }

  /** Journalise l'opération sensible sur l'organisation (CON-005, PMS §11). */
  private void publish(
      String actor, AuditAction action, Organization organization, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "ORGANIZATION",
            organization.getId() == null ? null : organization.getId().toString(),
            organization.getId(),
            null,
            summary));
  }
}
