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
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationPermissionGrantRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationPermissionResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionGrant;
import fr.ece.project_management_service.organisation.mapper.OrganizationPermissionMapper;
import fr.ece.project_management_service.organisation.repository.OrganizationPermissionGrantRepository;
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

/** Règles métier du provider de permissions explicites, réservées au propriétaire. */
@ExtendWith(MockitoExtension.class)
class OrganizationPermissionServiceProviderTest {

  @Mock private OrganizationPermissionGrantRepository permissionGrantRepository;
  @Mock private OrganizationAuthorization authorization;
  @Mock private OrganizationPermissionMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private OrganizationPermissionServiceProvider provider;
  private UUID organizationId;
  private Organization organization;

  @BeforeEach
  void setUp() {
    provider =
        new OrganizationPermissionServiceProvider(
            permissionGrantRepository, authorization, mapper, auditPublisher);
    organizationId = UUID.randomUUID();
    organization = new Organization();
    organization.setId(organizationId);
    organization.setOwnerUserId("alice");
    when(authorization.requireOrganization(organizationId)).thenReturn(organization);
    when(authorization.actorId()).thenReturn("alice");
  }

  private OrganizationPermissionGrant grant(String adminUserId, OrganizationPermissionCode code) {
    OrganizationPermissionGrant grant = new OrganizationPermissionGrant();
    grant.setId(UUID.randomUUID());
    grant.setOrganizationId(organizationId);
    grant.setAdminUserId(adminUserId);
    grant.setPermissionCode(code.name());
    grant.setGrantedByUserId("alice");
    return grant;
  }

  @Test
  void grantRejectsNonActiveAdmin() {
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(false);
    OrganizationPermissionGrantRequest request =
        new OrganizationPermissionGrantRequest("bob", OrganizationPermissionCode.MANAGE_MEMBERS);

    assertThatThrownBy(() -> provider.grant(organizationId, request))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(permissionGrantRepository, never()).save(any());
  }

  @Test
  void grantRejectsDuplicatePermission() {
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(true);
    when(permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
            organizationId, "bob", OrganizationPermissionCode.MANAGE_MEMBERS.name()))
        .thenReturn(true);
    OrganizationPermissionGrantRequest request =
        new OrganizationPermissionGrantRequest("bob", OrganizationPermissionCode.MANAGE_MEMBERS);

    assertThatThrownBy(() -> provider.grant(organizationId, request))
        .isInstanceOf(ConflictException.class);
    verify(permissionGrantRepository, never()).save(any());
  }

  @Test
  void grantPersistsGrantWithActorAsGranter() {
    when(authorization.isActiveMember(organizationId, "bob")).thenReturn(true);
    when(permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
            organizationId, "bob", OrganizationPermissionCode.MANAGE_MEMBERS.name()))
        .thenReturn(false);
    when(permissionGrantRepository.save(any(OrganizationPermissionGrant.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(OrganizationPermissionGrant.class)))
        .thenReturn(
            new OrganizationPermissionResponse(
                UUID.randomUUID(),
                organizationId,
                "bob",
                OrganizationPermissionCode.MANAGE_MEMBERS.name(),
                "alice",
                null));
    OrganizationPermissionGrantRequest request =
        new OrganizationPermissionGrantRequest("bob", OrganizationPermissionCode.MANAGE_MEMBERS);

    provider.grant(organizationId, request);

    ArgumentCaptor<OrganizationPermissionGrant> captor =
        ArgumentCaptor.forClass(OrganizationPermissionGrant.class);
    verify(permissionGrantRepository).save(captor.capture());
    assertThat(captor.getValue().getAdminUserId()).isEqualTo("bob");
    assertThat(captor.getValue().getPermissionCode())
        .isEqualTo(OrganizationPermissionCode.MANAGE_MEMBERS.name());
    assertThat(captor.getValue().getGrantedByUserId()).isEqualTo("alice");
    assertThat(captor.getValue().getCreatedBy()).isEqualTo("alice");
  }

  @Test
  void listMapsGrantsOfOrganization() {
    OrganizationPermissionGrant grant = grant("bob", OrganizationPermissionCode.MANAGE_MEMBERS);
    when(permissionGrantRepository.findByOrganizationId(any(UUID.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(grant)));
    OrganizationPermissionResponse expected =
        new OrganizationPermissionResponse(
            grant.getId(),
            organizationId,
            "bob",
            OrganizationPermissionCode.MANAGE_MEMBERS.name(),
            "alice",
            null);
    when(mapper.toResponse(grant)).thenReturn(expected);

    PageResponse<OrganizationPermissionResponse> page = provider.list(organizationId, 0, 20, null);

    assertThat(page.content()).containsExactly(expected);
  }

  @Test
  void revokeDeletesExistingGrant() {
    OrganizationPermissionGrant grant = grant("bob", OrganizationPermissionCode.MANAGE_MEMBERS);
    when(permissionGrantRepository.findByIdAndOrganizationId(grant.getId(), organizationId))
        .thenReturn(Optional.of(grant));

    provider.revoke(organizationId, grant.getId());

    verify(permissionGrantRepository).delete(grant);
  }

  @Test
  void revokeFailsWhenGrantNotFound() {
    UUID grantId = UUID.randomUUID();
    when(permissionGrantRepository.findByIdAndOrganizationId(grantId, organizationId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> provider.revoke(organizationId, grantId))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
