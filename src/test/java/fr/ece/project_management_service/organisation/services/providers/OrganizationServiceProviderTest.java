package fr.ece.project_management_service.organisation.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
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
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

/** Règles métier du provider d'organisation (PMS-ORG-001/002). */
@ExtendWith(MockitoExtension.class)
class OrganizationServiceProviderTest {

  @Mock private OrganizationRepository organizationRepository;
  @Mock private OrganizationAuthorization authorization;
  @Mock private OrganizationMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private OrganizationServiceProvider provider;

  @BeforeEach
  void setUp() {
    provider =
        new OrganizationServiceProvider(
            organizationRepository, authorization, mapper, auditPublisher);
  }

  @Test
  void createAssignsAuthenticatedActorAsOwnerAndActiveStatus() {
    when(authorization.actorId()).thenReturn("alice");
    when(organizationRepository.save(any(Organization.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    OrganizationResponse expected =
        new OrganizationResponse(
            UUID.randomUUID(), "Acme", "desc", OrganizationStatus.ACTIVE, "alice", null, null);
    when(mapper.toResponse(any(Organization.class))).thenReturn(expected);

    OrganizationResponse response = provider.create(new OrganizationCreateRequest("Acme", "desc"));

    ArgumentCaptor<Organization> captor = ArgumentCaptor.forClass(Organization.class);
    verify(organizationRepository).save(captor.capture());
    Organization saved = captor.getValue();
    assertThat(saved.getOwnerUserId()).isEqualTo("alice");
    assertThat(saved.getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
    assertThat(saved.getCreatedBy()).isEqualTo("alice");
    assertThat(response).isSameAs(expected);
  }

  @Test
  void getDelegatesToViewableCheck() {
    UUID id = UUID.randomUUID();
    Organization organization = new Organization();
    organization.setId(id);
    when(authorization.requireOrganization(id)).thenReturn(organization);
    when(authorization.actorId()).thenReturn("mallory");
    doThrow(new AccessDeniedException("refus"))
        .when(authorization)
        .requireViewable(organization, "mallory");

    assertThatThrownBy(() -> provider.get(id)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void updateRequiresOwnerOrPermission() {
    UUID id = UUID.randomUUID();
    Organization organization = new Organization();
    organization.setId(id);
    when(authorization.requireOrganization(id)).thenReturn(organization);
    when(authorization.actorId()).thenReturn("bob");
    doThrow(new AccessDeniedException("refus"))
        .when(authorization)
        .requireOwnerOrPermission(
            organization, "bob", OrganizationPermissionCode.MANAGE_ORGANIZATION);

    OrganizationUpdateRequest request =
        new OrganizationUpdateRequest("Nouveau", null, OrganizationStatus.ARCHIVED);
    assertThatThrownBy(() -> provider.update(id, request))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void listVisibleMapsPageOfVisibleOrganizations() {
    when(authorization.actorId()).thenReturn("alice");
    Organization organization = new Organization();
    organization.setId(UUID.randomUUID());
    when(organizationRepository.findVisibleToActor(
            eq("alice"), eq(MembershipStatus.ACTIVE), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(organization)));
    OrganizationResponse expected =
        new OrganizationResponse(
            organization.getId(), "Acme", null, OrganizationStatus.ACTIVE, "alice", null, null);
    when(mapper.toResponse(organization)).thenReturn(expected);

    PageResponse<OrganizationResponse> page = provider.listVisible(null, null, null);

    assertThat(page.content()).containsExactly(expected);
    assertThat(page.totalElements()).isEqualTo(1);
  }

  @Test
  void isOwnerReturnsFalseWhenOrganizationMissing() {
    UUID id = UUID.randomUUID();
    when(organizationRepository.findByIdAndDeletedAtIsNull(id))
        .thenReturn(java.util.Optional.empty());

    assertThat(provider.isOwner(id, "alice")).isFalse();
  }

  @Test
  void isOwnerReturnsTrueForOwner() {
    UUID id = UUID.randomUUID();
    Organization organization = new Organization();
    organization.setId(id);
    organization.setOwnerUserId("alice");
    when(organizationRepository.findByIdAndDeletedAtIsNull(id))
        .thenReturn(java.util.Optional.of(organization));

    assertThat(provider.isOwner(id, "alice")).isTrue();
  }

  @Test
  void isActiveMemberDelegatesToAuthorization() {
    UUID id = UUID.randomUUID();
    when(authorization.isActiveMember(id, "bob")).thenReturn(true);

    assertThat(provider.isActiveMember(id, "bob")).isTrue();
  }
}
