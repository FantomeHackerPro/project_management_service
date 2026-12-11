package fr.ece.project_management_service.integration.authorization.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.common.exception.AuthorizationUnavailableException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.authorization.AuthorizationRequestFactory;
import fr.ece.project_management_service.integration.identity.AspenAccountStatus;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.IdentityProfile;
import fr.ece.project_management_service.integration.security.IdentityActorIdResolver;
import fr.ece.project_management_service.integration.security.SecurityServiceClient;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/**
 * Chaîne d'autorisation métier : statut du compte ASPEN, identité acteur, décision Security et fail
 * closed (KC-PM-005/007, SEC-INT-F-004 à F-008).
 */
@ExtendWith(MockitoExtension.class)
class AuthorizationServiceProviderTest {

  @Mock private IdentityClient identityClient;
  @Mock private SecurityServiceClient securityServiceClient;
  @Mock private CurrentActor currentActor;

  private AuthorizationServiceProvider service;

  @BeforeEach
  void setUp() {
    service =
        new AuthorizationServiceProvider(
            identityClient,
            new IdentityActorIdResolver(),
            new AuthorizationRequestFactory(),
            securityServiceClient,
            currentActor);
  }

  @Test
  void deniesAndSkipsSecurityWhenAccountIsNotActive() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(IdentityProfile.unknown("alice"));

    assertThatThrownBy(
            () ->
                service.requirePermission(
                    "organization.create", "ORGANIZATION", null, null, null, Map.of()))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(securityServiceClient);
  }

  @Test
  void deniesWith403WhenSecurityDecisionIsDeny() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", "asp-uuid-1"));
    when(securityServiceClient.decide(any(AuthorizationDecisionRequest.class)))
        .thenReturn(Decision.DENY);

    assertThatThrownBy(
            () ->
                service.requirePermission(
                    "organization.read", "ORGANIZATION", null, null, null, Map.of()))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void propagatesUnavailableDecisionSoThatNoOperationIsExecuted() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", "asp-uuid-1"));
    when(securityServiceClient.decide(any(AuthorizationDecisionRequest.class)))
        .thenThrow(new AuthorizationUnavailableException(null));

    assertThatThrownBy(
            () ->
                service.requirePermission(
                    "organization.read", "ORGANIZATION", null, null, null, Map.of()))
        .isInstanceOf(AuthorizationUnavailableException.class);
  }

  @Test
  void allowsAndForwardsBusinessIdentityWithOrganizationScope() {
    UUID organizationId = UUID.randomUUID();
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", "asp-uuid-1"));
    when(securityServiceClient.decide(any(AuthorizationDecisionRequest.class)))
        .thenReturn(Decision.ALLOW);

    String actor =
        service.requirePermission(
            "organization.update",
            "ORGANIZATION",
            organizationId.toString(),
            organizationId,
            null,
            Map.of());

    assertThat(actor).isEqualTo("alice");
    ArgumentCaptor<AuthorizationDecisionRequest> captor =
        ArgumentCaptor.forClass(AuthorizationDecisionRequest.class);
    verify(securityServiceClient).decide(captor.capture());
    AuthorizationDecisionRequest request = captor.getValue();
    // KC-PM-002 / OPEN-01 : Security reçoit l'identifiant métier ASPEN, pas le `sub`.
    assertThat(request.actorId()).isEqualTo("asp-uuid-1");
    assertThat(request.action()).isEqualTo("organization.update");
    assertThat(request.resourceType()).isEqualTo("ORGANIZATION");
  }

  @Test
  void fallsBackToSubjectWhenBusinessIdentityIsMissing() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", null));
    when(securityServiceClient.decide(any(AuthorizationDecisionRequest.class)))
        .thenReturn(Decision.ALLOW);

    service.requirePermission("organization.read", "ORGANIZATION", null, null, null, Map.of());

    ArgumentCaptor<AuthorizationDecisionRequest> captor =
        ArgumentCaptor.forClass(AuthorizationDecisionRequest.class);
    verify(securityServiceClient).decide(captor.capture());
    // Contrat Identity provisoire (OQ-002 / OQ-B / OQ-C) : repli documenté sur le `sub`.
    assertThat(captor.getValue().actorId()).isEqualTo("alice");
  }

  private static IdentityProfile activeProfile(String sub, String businessIdentity) {
    return new IdentityProfile(sub, businessIdentity, AspenAccountStatus.ACTIVE, null, null);
  }
}
