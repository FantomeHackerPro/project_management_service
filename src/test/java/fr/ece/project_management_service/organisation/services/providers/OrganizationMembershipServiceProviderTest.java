package fr.ece.project_management_service.organisation.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMemberAddRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMembershipUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationMembershipResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import fr.ece.project_management_service.organisation.mapper.OrganizationMembershipMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.services.OrganizationAuthorization;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/** Règles métier du provider d'adhésion (PMS-ORG-005). */
@ExtendWith(MockitoExtension.class)
class OrganizationMembershipServiceProviderTest {

  @Mock private OrganizationMembershipRepository membershipRepository;
  @Mock private OrganizationAuthorization authorization;
  @Mock private OrganizationMembershipMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private OrganizationMembershipServiceProvider provider;
  private UUID organizationId;
  private Organization organization;

  @BeforeEach
  void setUp() {
    provider =
        new OrganizationMembershipServiceProvider(
            membershipRepository, authorization, mapper, auditPublisher);
    organizationId = UUID.randomUUID();
    organization = new Organization();
    organization.setId(organizationId);
    organization.setOwnerUserId("alice");
    when(authorization.requireOrganization(organizationId)).thenReturn(organization);
    when(authorization.actorId()).thenReturn("alice");
  }

  private OrganizationMembership membership(String userId, MembershipStatus status) {
    OrganizationMembership membership = new OrganizationMembership();
    membership.setId(UUID.randomUUID());
    membership.setOrganizationId(organizationId);
    membership.setUserId(userId);
    membership.setStatus(status);
    return membership;
  }

  @Test
  void addRejectsOwner() {
    assertThatThrownBy(
            () -> provider.add(organizationId, new OrganizationMemberAddRequest("alice")))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void addRejectsAlreadyActiveMember() {
    when(membershipRepository.findByOrganizationIdAndUserId(organizationId, "bob"))
        .thenReturn(Optional.of(membership("bob", MembershipStatus.ACTIVE)));

    assertThatThrownBy(() -> provider.add(organizationId, new OrganizationMemberAddRequest("bob")))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void addReactivatesRemovedMember() {
    OrganizationMembership removed = membership("bob", MembershipStatus.REMOVED);
    when(membershipRepository.findByOrganizationIdAndUserId(organizationId, "bob"))
        .thenReturn(Optional.of(removed));
    when(membershipRepository.save(any(OrganizationMembership.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(OrganizationMembership.class)))
        .thenReturn(
            new OrganizationMembershipResponse(
                removed.getId(), organizationId, "bob", MembershipStatus.ACTIVE, null, null, null));

    provider.add(organizationId, new OrganizationMemberAddRequest("bob"));

    ArgumentCaptor<OrganizationMembership> captor =
        ArgumentCaptor.forClass(OrganizationMembership.class);
    verify(membershipRepository).save(captor.capture());
    assertThat(captor.getValue().getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    assertThat(captor.getValue().getJoinedAt()).isNotNull();
  }

  @Test
  void updateStatusRejectsOwner() {
    OrganizationMembership ownerMembership = membership("alice", MembershipStatus.ACTIVE);
    when(membershipRepository.findByIdAndOrganizationId(ownerMembership.getId(), organizationId))
        .thenReturn(Optional.of(ownerMembership));

    OrganizationMembershipUpdateRequest request =
        new OrganizationMembershipUpdateRequest(MembershipStatus.SUSPENDED);

    assertThatThrownBy(
            () -> provider.updateStatus(organizationId, ownerMembership.getId(), request))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void removeRejectsOwner() {
    OrganizationMembership ownerMembership = membership("alice", MembershipStatus.ACTIVE);
    when(membershipRepository.findByIdAndOrganizationId(ownerMembership.getId(), organizationId))
        .thenReturn(Optional.of(ownerMembership));

    assertThatThrownBy(() -> provider.remove(organizationId, ownerMembership.getId()))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void removeMarksMembershipAsRemoved() {
    OrganizationMembership memberMembership = membership("bob", MembershipStatus.ACTIVE);
    when(membershipRepository.findByIdAndOrganizationId(memberMembership.getId(), organizationId))
        .thenReturn(Optional.of(memberMembership));
    when(membershipRepository.save(any(OrganizationMembership.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.remove(organizationId, memberMembership.getId());

    ArgumentCaptor<OrganizationMembership> captor =
        ArgumentCaptor.forClass(OrganizationMembership.class);
    verify(membershipRepository).save(captor.capture());
    assertThat(captor.getValue().getStatus()).isEqualTo(MembershipStatus.REMOVED);
  }

  @Test
  void listMapsMembershipsOfOrganization() {
    OrganizationMembership member = membership("bob", MembershipStatus.ACTIVE);
    when(membershipRepository.findByOrganizationId(any(UUID.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(member)));
    OrganizationMembershipResponse expected =
        new OrganizationMembershipResponse(
            member.getId(), organizationId, "bob", MembershipStatus.ACTIVE, null, null, null);
    when(mapper.toResponse(member)).thenReturn(expected);

    PageResponse<OrganizationMembershipResponse> page = provider.list(organizationId, 0, 20, null);

    assertThat(page.content()).containsExactly(expected);
  }
}
