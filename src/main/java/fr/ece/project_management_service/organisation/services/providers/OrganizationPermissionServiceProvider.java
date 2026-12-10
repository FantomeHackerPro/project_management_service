package fr.ece.project_management_service.organisation.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationPermissionGrantRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationPermissionResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionGrant;
import fr.ece.project_management_service.organisation.mapper.OrganizationPermissionMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationPermissionGrantRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import fr.ece.project_management_service.organisation.services.OrganizationPermissionService;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link OrganizationPermissionService} (PMS-ORG-006, Owner-only). */
@Service
@Transactional
public class OrganizationPermissionServiceProvider implements OrganizationPermissionService {

  private static final Set<String> SORTABLE = Set.of("createdAt", "permissionCode", "adminUserId");
  private static final String RESOURCE_TYPE = "ORGANIZATION_PERMISSION_GRANT";

  private final OrganizationPermissionGrantRepository permissionGrantRepository;
  private final OrganizationAuthorization authorization;
  private final OrganizationPermissionMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public OrganizationPermissionServiceProvider(
      OrganizationPermissionGrantRepository permissionGrantRepository,
      OrganizationAuthorization authorization,
      OrganizationPermissionMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.permissionGrantRepository = permissionGrantRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public OrganizationPermissionResponse grant(
      UUID organizationId, OrganizationPermissionGrantRequest request) {
    authorization.requireAuthorized(
        "organization.permission.manage", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwner(organization, actor);

    if (!authorization.isActiveMember(organizationId, request.adminUserId())) {
      throw new BusinessRuleViolationException(
          "L'administrateur doit être membre actif de l'organisation.");
    }
    if (permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
        organizationId, request.adminUserId(), request.permissionCode().name())) {
      throw new ConflictException("Cette permission est déjà attribuée à cet administrateur.");
    }

    OrganizationPermissionGrant grant = new OrganizationPermissionGrant();
    grant.setOrganizationId(organizationId);
    grant.setAdminUserId(request.adminUserId());
    grant.setPermissionCode(request.permissionCode().name());
    grant.setGrantedByUserId(actor);
    grant.setCreatedBy(actor);
    grant.setUpdatedBy(actor);
    OrganizationPermissionGrant saved = permissionGrantRepository.save(grant);
    publish(
        actor,
        AuditAction.GRANT_PERMISSION,
        organizationId,
        saved,
        Map.of("adminUserId", saved.getAdminUserId(), "permissionCode", saved.getPermissionCode()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OrganizationPermissionResponse> list(
      UUID organizationId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(
        "organization.permission.read", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwner(organization, actor);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    return PageResponse.from(
        permissionGrantRepository.findByOrganizationId(organizationId, pageable),
        mapper::toResponse);
  }

  @Override
  public void revoke(UUID organizationId, UUID grantId) {
    authorization.requireAuthorized(
        "organization.permission.manage", RESOURCE_TYPE, grantId.toString(), organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwner(organization, actor);
    OrganizationPermissionGrant grant =
        permissionGrantRepository
            .findByIdAndOrganizationId(grantId, organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Permission introuvable."));
    publish(
        actor,
        AuditAction.REVOKE_PERMISSION,
        organizationId,
        grant,
        Map.of("adminUserId", grant.getAdminUserId(), "permissionCode", grant.getPermissionCode()));
    permissionGrantRepository.delete(grant);
  }

  /** Journalise l'octroi/retrait de permission d'organisation (CON-005, PMS §11). */
  private void publish(
      String actor,
      AuditAction action,
      UUID organizationId,
      OrganizationPermissionGrant grant,
      Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "ORGANIZATION_PERMISSION_GRANT",
            grant.getId() == null ? null : grant.getId().toString(),
            organizationId,
            null,
            summary));
  }
}
