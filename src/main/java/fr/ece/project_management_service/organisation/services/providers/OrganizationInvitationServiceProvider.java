package fr.ece.project_management_service.organisation.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.InvitationStatus;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationInvitationRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationInvitation;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.mapper.OrganizationInvitationMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationInvitationRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import fr.ece.project_management_service.organisation.services.OrganizationInvitationService;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link OrganizationInvitationService} (PMS-ORG-003/004). */
@Service
@Transactional
public class OrganizationInvitationServiceProvider implements OrganizationInvitationService {

  private static final Set<String> SORTABLE = Set.of("status", "createdAt", "expiresAt");
  private static final int TOKEN_BYTES = 32;
  private static final String RESOURCE_TYPE = "ORGANIZATION_INVITATION";

  private final OrganizationInvitationRepository invitationRepository;
  private final OrganizationMembershipRepository membershipRepository;
  private final OrganizationAuthorization authorization;
  private final OrganizationInvitationMapper mapper;
  private final AuditEventPublisher auditPublisher;
  private final SecureRandom secureRandom = new SecureRandom();
  private final Duration invitationTtl;

  public OrganizationInvitationServiceProvider(
      OrganizationInvitationRepository invitationRepository,
      OrganizationMembershipRepository membershipRepository,
      OrganizationAuthorization authorization,
      OrganizationInvitationMapper mapper,
      @Value("${app.organisation.invitation-ttl-days:7}") long invitationTtlDays,
      AuditEventPublisher auditPublisher) {
    this.invitationRepository = invitationRepository;
    this.membershipRepository = membershipRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.invitationTtl = Duration.ofDays(invitationTtlDays);
    this.auditPublisher = auditPublisher;
  }

  @Override
  public OrganizationInvitationResponse invite(
      UUID organizationId, OrganizationInvitationRequest request) {
    authorization.requireAuthorized(
        "organization.invitation.create", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);

    if (authorization.isActiveMember(organizationId, request.inviteeUserId())) {
      throw new ConflictException("L'utilisateur est déjà membre actif de l'organisation.");
    }
    if (invitationRepository.existsByOrganizationIdAndInviteeUserIdAndStatus(
        organizationId, request.inviteeUserId(), InvitationStatus.PENDING)) {
      throw new ConflictException("Une invitation est déjà en attente pour cet utilisateur.");
    }

    OrganizationInvitation invitation = new OrganizationInvitation();
    invitation.setOrganizationId(organizationId);
    invitation.setInviteeUserId(request.inviteeUserId());
    invitation.setInviteeEmail(request.inviteeEmail());
    invitation.setInvitedByUserId(actor);
    invitation.setStatus(InvitationStatus.PENDING);
    invitation.setTokenReference(newTokenReference());
    invitation.setExpiresAt(Instant.now().plus(invitationTtl));
    invitation.setCreatedBy(actor);
    invitation.setUpdatedBy(actor);
    OrganizationInvitation saved = invitationRepository.save(invitation);
    publish(
        actor,
        AuditAction.INVITE,
        organizationId,
        saved,
        Map.of("inviteeUserId", saved.getInviteeUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OrganizationInvitationResponse> list(
      UUID organizationId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(
        "organization.invitation.read", RESOURCE_TYPE, null, organizationId);
    Organization organization = authorization.requireOrganization(organizationId);
    String actor = authorization.actorId();
    authorization.requireOwnerOrPermission(
        organization, actor, OrganizationPermissionCode.MANAGE_MEMBERS);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    return PageResponse.from(
        invitationRepository.findByOrganizationId(organizationId, pageable), mapper::toResponse);
  }

  @Override
  public OrganizationInvitationResponse accept(UUID organizationId, UUID invitationId) {
    authorization.requireAuthorized(
        "organization.invitation.respond", RESOURCE_TYPE, invitationId.toString(), organizationId);
    authorization.requireOrganization(organizationId);
    OrganizationInvitation invitation = requireInvitation(organizationId, invitationId);
    String actor = authorization.actorId();
    requireInvitee(invitation, actor);

    if (invitation.getStatus() != InvitationStatus.PENDING) {
      throw new BusinessRuleViolationException("Cette invitation n'est plus en attente.");
    }
    if (invitation.getExpiresAt().isBefore(Instant.now())) {
      throw new BusinessRuleViolationException("Cette invitation a expiré.");
    }

    invitation.setStatus(InvitationStatus.ACCEPTED);
    invitation.setUpdatedBy(actor);
    OrganizationInvitation saved = invitationRepository.save(invitation);
    becomeActiveMember(organizationId, actor);
    publish(
        actor,
        AuditAction.ACCEPT_INVITATION,
        organizationId,
        saved,
        Map.of("inviteeUserId", saved.getInviteeUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  public OrganizationInvitationResponse decline(UUID organizationId, UUID invitationId) {
    authorization.requireAuthorized(
        "organization.invitation.respond", RESOURCE_TYPE, invitationId.toString(), organizationId);
    authorization.requireOrganization(organizationId);
    OrganizationInvitation invitation = requireInvitation(organizationId, invitationId);
    String actor = authorization.actorId();
    requireInvitee(invitation, actor);

    if (invitation.getStatus() != InvitationStatus.PENDING) {
      throw new BusinessRuleViolationException("Cette invitation n'est plus en attente.");
    }

    invitation.setStatus(InvitationStatus.DECLINED);
    invitation.setUpdatedBy(actor);
    OrganizationInvitation saved = invitationRepository.save(invitation);
    publish(
        actor,
        AuditAction.DECLINE_INVITATION,
        organizationId,
        saved,
        Map.of("inviteeUserId", saved.getInviteeUserId()));
    return mapper.toResponse(saved);
  }

  /** Journalise l'opération sensible sur les invitations (CON-005, PMS §11). */
  private void publish(
      String actor,
      AuditAction action,
      UUID organizationId,
      OrganizationInvitation invitation,
      Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "ORGANIZATION_INVITATION",
            invitation.getId() == null ? null : invitation.getId().toString(),
            organizationId,
            null,
            summary));
  }

  private OrganizationInvitation requireInvitation(UUID organizationId, UUID invitationId) {
    return invitationRepository
        .findByIdAndOrganizationId(invitationId, organizationId)
        .orElseThrow(() -> new ResourceNotFoundException("Invitation introuvable."));
  }

  private void requireInvitee(OrganizationInvitation invitation, String actor) {
    if (!invitation.getInviteeUserId().equals(actor)) {
      throw new AccessDeniedException("Seul l'invité peut répondre à cette invitation.");
    }
  }

  private void becomeActiveMember(UUID organizationId, String userId) {
    OrganizationMembership membership =
        membershipRepository
            .findByOrganizationIdAndUserId(organizationId, userId)
            .orElseGet(
                () -> {
                  OrganizationMembership created = new OrganizationMembership();
                  created.setOrganizationId(organizationId);
                  created.setUserId(userId);
                  created.setCreatedBy(userId);
                  return created;
                });
    membership.setStatus(MembershipStatus.ACTIVE);
    if (membership.getJoinedAt() == null) {
      membership.setJoinedAt(Instant.now());
    }
    membership.setUpdatedBy(userId);
    membershipRepository.save(membership);
  }

  /**
   * Génère une empreinte de jeton d'invitation (SHA-256). Seule l'empreinte est conservée ; le
   * jeton en clair n'est jamais persisté ni exposé (SEC-014). La remise du jeton à l'invité relève
   * d'Identity (hors périmètre PMS) — contrat à valider (OQ-003).
   */
  private String newTokenReference() {
    byte[] raw = new byte[TOKEN_BYTES];
    secureRandom.nextBytes(raw);
    try {
      byte[] hash = MessageDigest.getInstance("SHA-256").digest(raw);
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("Algorithme de hachage indisponible.", exception);
    }
  }
}
