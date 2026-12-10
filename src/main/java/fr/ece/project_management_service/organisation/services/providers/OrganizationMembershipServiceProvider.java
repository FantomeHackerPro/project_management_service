package fr.ece.project_management_service.organisation.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMemberAddRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMembershipUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationMembershipResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.mapper.OrganizationMembershipMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import fr.ece.project_management_service.organisation.services.OrganizationMembershipService;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link OrganizationMembershipService} (PMS-ORG-005). */
@Service
@Transactional
public class OrganizationMembershipServiceProvider implements OrganizationMembershipService {

  private static final Set<String> SORTABLE = Set.of("status", "createdAt", "joinedAt");
  private static final String RESOURCE_TYPE = "ORGANIZATION_MEMBERSHIP";

  private final OrganizationMembershipRepository membershipRepository;
  private final OrganizationAuthorization authorization;
  private final OrganizationMembershipMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public OrganizationMembershipServiceProvider(
      OrganizationMembershipRepository membershipRepository,
      OrganizationAuthorization authorization,
      OrganizationMembershipMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.membershipRepository = membershipRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OrganizationMembershipResponse> list(
      UUID organizationId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(
        "organization.membership.read", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    return PageResponse.from(
        membershipRepository.findByOrganizationId(organizationId, pageable), mapper::toResponse);
  }

  @Override
  public OrganizationMembershipResponse add(
      UUID organizationId, OrganizationMemberAddRequest request) {
    authorization.requireAuthorized(
        "organization.membership.manage", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);

    if (organization.getOwnerUserId().equals(request.userId())) {
      throw new ConflictException("Le propriétaire est déjà rattaché à l'organisation.");
    }

    OrganizationMembership membership =
        membershipRepository
            .findByOrganizationIdAndUserId(organizationId, request.userId())
            .orElseGet(
                () -> {
                  OrganizationMembership created = new OrganizationMembership();
                  created.setOrganizationId(organizationId);
                  created.setUserId(request.userId());
                  created.setCreatedBy(actor);
                  return created;
                });

    if (membership.getId() != null && membership.getStatus() == MembershipStatus.ACTIVE) {
      throw new ConflictException("L'utilisateur est déjà membre actif de l'organisation.");
    }

    membership.setStatus(MembershipStatus.ACTIVE);
    if (membership.getJoinedAt() == null) {
      membership.setJoinedAt(Instant.now());
    }
    membership.setUpdatedBy(actor);
    OrganizationMembership saved = membershipRepository.save(membership);
    publish(actor, AuditAction.ASSIGN, organizationId, saved, Map.of("userId", saved.getUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  public OrganizationMembershipResponse updateStatus(
      UUID organizationId, UUID membershipId, OrganizationMembershipUpdateRequest request) {
    authorization.requireAuthorized(
        "organization.membership.manage", RESOURCE_TYPE, membershipId.toString(), organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);
    OrganizationMembership membership = requireMembership(organizationId, membershipId);
    requireNotOwner(organization, membership, "modifié");

    membership.setStatus(request.status());
    if (request.status() == MembershipStatus.ACTIVE && membership.getJoinedAt() == null) {
      membership.setJoinedAt(Instant.now());
    }
    membership.setUpdatedBy(actor);
    OrganizationMembership saved = membershipRepository.save(membership);
    publish(actor, AuditAction.UPDATE, organizationId, saved, Map.of("userId", saved.getUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  public void remove(UUID organizationId, UUID membershipId) {
    authorization.requireAuthorized(
        "organization.membership.manage", RESOURCE_TYPE, membershipId.toString(), organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);
    OrganizationMembership membership = requireMembership(organizationId, membershipId);
    requireNotOwner(organization, membership, "retiré");

    membership.setStatus(MembershipStatus.REMOVED);
    membership.setUpdatedBy(actor);
    OrganizationMembership saved = membershipRepository.save(membership);
    publish(
        actor, AuditAction.UNASSIGN, organizationId, saved, Map.of("userId", saved.getUserId()));
  }

  /** Journalise le changement d'adhésion organisation (CON-005, PMS §11). */
  private void publish(
      String actor,
      AuditAction action,
      UUID organizationId,
      OrganizationMembership membership,
      Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "ORGANIZATION_MEMBERSHIP",
            membership.getId() == null ? null : membership.getId().toString(),
            organizationId,
            null,
            summary));
  }

  private OrganizationMembership requireMembership(UUID organizationId, UUID membershipId) {
    return membershipRepository
        .findByIdAndOrganizationId(membershipId, organizationId)
        .orElseThrow(() -> new ResourceNotFoundException("Adhésion introuvable."));
  }

  private void requireNotOwner(
      Organization organization, OrganizationMembership membership, String action) {
    if (organization.getOwnerUserId().equals(membership.getUserId())) {
      throw new BusinessRuleViolationException(
          "Le propriétaire ne peut pas être " + action + " de l'organisation.");
    }
  }
}
