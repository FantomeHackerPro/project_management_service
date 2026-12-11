package fr.ece.project_management_service.organisation.services;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationPermissionGrantRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Règles d'isolation et d'autorisation locales du module organisation (SEC-016/017, CON-003). */
@ExtendWith(MockitoExtension.class)
class OrganizationAuthorizationTest {

  @Mock private OrganizationRepository organizationRepository;
  @Mock private OrganizationMembershipRepository membershipRepository;
  @Mock private OrganizationPermissionGrantRepository permissionGrantRepository;
  @Mock private CurrentActor currentActor;
  @Mock private AuthorizationService authorizationService;

  private OrganizationAuthorization authorization;

  @BeforeEach
  void setUp() {
    authorization =
        new OrganizationAuthorization(
            organizationRepository,
            membershipRepository,
            permissionGrantRepository,
            currentActor,
            authorizationService);
  }

  private Organization ownedBy(String owner) {
    Organization organization = new Organization();
    organization.setId(UUID.randomUUID());
    organization.setOwnerUserId(owner);
    return organization;
  }

  @Test
  void requireOrganizationThrowsNotFoundWhenAbsent() {
    UUID id = UUID.randomUUID();
    when(organizationRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authorization.requireOrganization(id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void requireViewableAllowsOwner() {
    Organization organization = ownedBy("alice");

    assertThatCode(() -> authorization.requireViewable(organization, "alice"))
        .doesNotThrowAnyException();
  }

  @Test
  void requireViewableAllowsActiveMember() {
    Organization organization = ownedBy("alice");
    when(membershipRepository.existsByOrganizationIdAndUserIdAndStatus(
            organization.getId(), "bob", MembershipStatus.ACTIVE))
        .thenReturn(true);

    assertThatCode(() -> authorization.requireViewable(organization, "bob"))
        .doesNotThrowAnyException();
  }

  @Test
  void requireViewableDeniesOutsider() {
    Organization organization = ownedBy("alice");
    when(membershipRepository.existsByOrganizationIdAndUserIdAndStatus(
            organization.getId(), "mallory", MembershipStatus.ACTIVE))
        .thenReturn(false);

    assertThatThrownBy(() -> authorization.requireViewable(organization, "mallory"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void requireOwnerDeniesNonOwner() {
    Organization organization = ownedBy("alice");

    assertThatThrownBy(() -> authorization.requireOwner(organization, "bob"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void requireOwnerOrPermissionAllowsGrantedAdmin() {
    Organization organization = ownedBy("alice");
    when(permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
            organization.getId(), "bob", OrganizationPermissionCode.MANAGE_MEMBERS.name()))
        .thenReturn(true);

    assertThatCode(
            () ->
                authorization.requireOwnerOrPermission(
                    organization, "bob", OrganizationPermissionCode.MANAGE_MEMBERS))
        .doesNotThrowAnyException();
  }

  @Test
  void requireOwnerOrPermissionDeniesWhenNoGrant() {
    Organization organization = ownedBy("alice");
    when(permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
            organization.getId(), "bob", OrganizationPermissionCode.MANAGE_MEMBERS.name()))
        .thenReturn(false);

    assertThatThrownBy(
            () ->
                authorization.requireOwnerOrPermission(
                    organization, "bob", OrganizationPermissionCode.MANAGE_MEMBERS))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void requireAuthorizedDelegatesToChainWithOrganizationContext() {
    UUID organizationId = UUID.randomUUID();

    authorization.requireAuthorized(
        "organization.read", "ORGANIZATION", organizationId.toString(), organizationId);

    verify(authorizationService)
        .requirePermission(
            "organization.read",
            "ORGANIZATION",
            organizationId.toString(),
            organizationId,
            null,
            Map.of());
  }

  @Test
  void requireAuthorizedPropagatesChainDenial() {
    UUID organizationId = UUID.randomUUID();
    doThrow(new AccessDeniedException("refus"))
        .when(authorizationService)
        .requirePermission(anyString(), anyString(), any(), any(), any(), any());

    assertThatThrownBy(
            () ->
                authorization.requireAuthorized(
                    "organization.create", "ORGANIZATION", null, organizationId))
        .isInstanceOf(AccessDeniedException.class);
  }
}
