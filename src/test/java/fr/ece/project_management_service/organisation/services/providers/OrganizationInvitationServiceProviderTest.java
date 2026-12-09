package fr.ece.project_management_service.organisation.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.enums.InvitationStatus;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationInvitationRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationInvitation;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import fr.ece.project_management_service.organisation.mapper.OrganizationInvitationMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationInvitationRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Règles métier du provider d'invitation (PMS-ORG-003/004). */
@ExtendWith(MockitoExtension.class)
class OrganizationInvitationServiceProviderTest {

  private static final long TTL_DAYS = 7L;

  @Mock private OrganizationInvitationRepository invitationRepository;
  @Mock private OrganizationMembershipRepository membershipRepository;
  @Mock private OrganizationAuthorization authorization;
  @Mock private OrganizationInvitationMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private OrganizationInvitationServiceProvider provider;
  private UUID organizationId;
  private Organization organization;

  @BeforeEach
  void setUp() {
    provider =
        new OrganizationInvitationServiceProvider(
            invitationRepository,
            membershipRepository,
            authorization,
            mapper,
            TTL_DAYS,
            auditPublisher);
    organizationId = UUID.randomUUID();
    organization = new Organization();
    organization.setId(organizationId);
    organization.setOwnerUserId("alice");
    when(authorization.requireOrganization(organizationId)).thenReturn(organization);
  }

  private OrganizationInvitation invitation(
      String invitee, InvitationStatus status, Instant expiresAt) {
    OrganizationInvitation invitation = new OrganizationInvitation();
    invitation.setId(UUID.randomUUID());
    invitation.setOrganizationId(organizationId);
    invitation.setInviteeUserId(invitee);
    invitation.setStatus(status);
    invitation.setExpiresAt(expiresAt);
    return invitation;
  }

  @Test
  void inviteIsRejectedWhenUserIsAlreadyActiveMember() {
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(true);

    OrganizationInvitationRequest request = new OrganizationInvitationRequest("bob", null);

    assertThatThrownBy(() -> provider.invite(organizationId, request))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void inviteIsRejectedWhenPendingInvitationExists() {
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(false);
    when(invitationRepository.existsByOrganizationIdAndInviteeUserIdAndStatus(
            organizationId, "bob", InvitationStatus.PENDING))
        .thenReturn(true);

    OrganizationInvitationRequest request = new OrganizationInvitationRequest("bob", null);

    assertThatThrownBy(() -> provider.invite(organizationId, request))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void inviteCreatesPendingInvitationWithExpiryAndHashedToken() {
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(false);
    when(invitationRepository.existsByOrganizationIdAndInviteeUserIdAndStatus(
            organizationId, "bob", InvitationStatus.PENDING))
        .thenReturn(false);
    when(invitationRepository.save(any(OrganizationInvitation.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(OrganizationInvitation.class)))
        .thenReturn(
            new OrganizationInvitationResponse(
                UUID.randomUUID(),
                organizationId,
                "bob",
                null,
                "alice",
                InvitationStatus.PENDING,
                null,
                null));

    provider.invite(organizationId, new OrganizationInvitationRequest("bob", null));

    ArgumentCaptor<OrganizationInvitation> captor =
        ArgumentCaptor.forClass(OrganizationInvitation.class);
    verify(invitationRepository).save(captor.capture());
    OrganizationInvitation saved = captor.getValue();
    assertThat(saved.getStatus()).isEqualTo(InvitationStatus.PENDING);
    assertThat(saved.getInvitedByUserId()).isEqualTo("alice");
    assertThat(saved.getTokenReference()).hasSize(64);
    assertThat(saved.getExpiresAt()).isAfter(Instant.now());
  }

  @Test
  void acceptIsDeniedForActorThatIsNotTheInvitee() {
    OrganizationInvitation invitation =
        invitation("bob", InvitationStatus.PENDING, Instant.now().plusSeconds(3600));
    when(invitationRepository.findByIdAndOrganizationId(invitation.getId(), organizationId))
        .thenReturn(Optional.of(invitation));
    when(authorization.actorId()).thenReturn("carol");

    assertThatThrownBy(() -> provider.accept(organizationId, invitation.getId()))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void acceptIsRejectedWhenInvitationExpired() {
    OrganizationInvitation invitation =
        invitation("bob", InvitationStatus.PENDING, Instant.now().minusSeconds(60));
    when(invitationRepository.findByIdAndOrganizationId(invitation.getId(), organizationId))
        .thenReturn(Optional.of(invitation));
    when(authorization.actorId()).thenReturn("bob");

    assertThatThrownBy(() -> provider.accept(organizationId, invitation.getId()))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(membershipRepository, never()).save(any(OrganizationMembership.class));
  }

  @Test
  void acceptCreatesActiveMembership() {
    OrganizationInvitation invitation =
        invitation("bob", InvitationStatus.PENDING, Instant.now().plusSeconds(3600));
    when(invitationRepository.findByIdAndOrganizationId(invitation.getId(), organizationId))
        .thenReturn(Optional.of(invitation));
    when(authorization.actorId()).thenReturn("bob");
    when(invitationRepository.save(any(OrganizationInvitation.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(membershipRepository.findByOrganizationIdAndUserId(organizationId, "bob"))
        .thenReturn(Optional.empty());
    when(mapper.toResponse(any(OrganizationInvitation.class)))
        .thenReturn(
            new OrganizationInvitationResponse(
                invitation.getId(),
                organizationId,
                "bob",
                null,
                "alice",
                InvitationStatus.ACCEPTED,
                invitation.getExpiresAt(),
                null));

    provider.accept(organizationId, invitation.getId());

    ArgumentCaptor<OrganizationMembership> captor =
        ArgumentCaptor.forClass(OrganizationMembership.class);
    verify(membershipRepository).save(captor.capture());
    OrganizationMembership membership = captor.getValue();
    assertThat(membership.getUserId()).isEqualTo("bob");
    assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    assertThat(membership.getJoinedAt()).isNotNull();
    assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
  }

  @Test
  void declineDoesNotCreateMembership() {
    OrganizationInvitation invitation =
        invitation("bob", InvitationStatus.PENDING, Instant.now().plusSeconds(3600));
    when(invitationRepository.findByIdAndOrganizationId(invitation.getId(), organizationId))
        .thenReturn(Optional.of(invitation));
    when(authorization.actorId()).thenReturn("bob");
    when(invitationRepository.save(any(OrganizationInvitation.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(OrganizationInvitation.class)))
        .thenReturn(
            new OrganizationInvitationResponse(
                invitation.getId(),
                organizationId,
                "bob",
                null,
                "alice",
                InvitationStatus.DECLINED,
                invitation.getExpiresAt(),
                null));

    provider.decline(organizationId, invitation.getId());

    assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.DECLINED);
    verify(membershipRepository, never()).save(any(OrganizationMembership.class));
  }
}
