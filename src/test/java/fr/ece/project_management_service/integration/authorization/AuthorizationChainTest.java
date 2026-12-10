package fr.ece.project_management_service.integration.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.identity.AspenAccountStatus;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.IdentityProfile;
import fr.ece.project_management_service.integration.security.SecurityDecision;
import fr.ece.project_management_service.integration.security.SecurityDecisionClient;
import fr.ece.project_management_service.integration.security.SecurityDecisionRequest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Chaîne d'autorisation : statut du compte ASPEN puis décision Security (KC-PM-005/007). */
@ExtendWith(MockitoExtension.class)
class AuthorizationChainTest {

  @Mock private IdentityClient identityClient;
  @Mock private SecurityDecisionClient securityDecisionClient;
  @Mock private CurrentActor currentActor;

  private AuthorizationChain chain;

  @BeforeEach
  void setUp() {
    chain = new AuthorizationChain(identityClient, securityDecisionClient, currentActor);
  }

  @Test
  void deniesAndSkipsSecurityWhenAccountIsNotActive() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(IdentityProfile.unknown("alice"));

    assertThatThrownBy(
            () ->
                chain.requireAuthorized(
                    "organization.create", "ORGANIZATION", null, null, null, Map.of()))
        .isInstanceOf(AccessDeniedException.class);
    verifyNoInteractions(securityDecisionClient);
  }

  @Test
  void deniesWhenSecurityDecisionIsDeny() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", "asp-uuid-1"));
    when(securityDecisionClient.decide(any(SecurityDecisionRequest.class)))
        .thenReturn(SecurityDecision.DENY);

    assertThatThrownBy(
            () ->
                chain.requireAuthorized(
                    "organization.read", "ORGANIZATION", null, null, null, Map.of()))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void allowsAndForwardsBusinessIdentityWhenAccountActiveAndAllowed() {
    UUID organizationId = UUID.randomUUID();
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", "asp-uuid-1"));
    when(securityDecisionClient.decide(any(SecurityDecisionRequest.class)))
        .thenReturn(SecurityDecision.ALLOW);

    String actor =
        chain.requireAuthorized(
            "organization.update",
            "ORGANIZATION",
            organizationId.toString(),
            organizationId,
            null,
            Map.of());

    assertThat(actor).isEqualTo("alice");
    ArgumentCaptor<SecurityDecisionRequest> captor =
        ArgumentCaptor.forClass(SecurityDecisionRequest.class);
    verify(securityDecisionClient).decide(captor.capture());
    SecurityDecisionRequest request = captor.getValue();
    // KC-PM-002 : Security reçoit l'identifiant métier ASPEN résolu, pas le `sub`.
    assertThat(request.actorUserId()).isEqualTo("asp-uuid-1");
    assertThat(request.action()).isEqualTo("organization.update");
    assertThat(request.resourceType()).isEqualTo("ORGANIZATION");
    assertThat(request.resourceId()).isEqualTo(organizationId.toString());
    assertThat(request.organizationId()).isEqualTo(organizationId);
    assertThat(request.projectId()).isNull();
  }

  @Test
  void fallsBackToSubjectWhenBusinessIdentityIsMissing() {
    when(currentActor.userId()).thenReturn("alice");
    when(identityClient.resolve("alice")).thenReturn(activeProfile("alice", null));
    when(securityDecisionClient.decide(any(SecurityDecisionRequest.class)))
        .thenReturn(SecurityDecision.ALLOW);

    chain.requireAuthorized("organization.read", "ORGANIZATION", null, null, null, Map.of());

    ArgumentCaptor<SecurityDecisionRequest> captor =
        ArgumentCaptor.forClass(SecurityDecisionRequest.class);
    verify(securityDecisionClient).decide(captor.capture());
    // Contrat Identity provisoire (OQ-B/OQ-C) : repli documenté sur le `sub`.
    assertThat(captor.getValue().actorUserId()).isEqualTo("alice");
  }

  private static IdentityProfile activeProfile(String sub, String businessIdentity) {
    return new IdentityProfile(sub, businessIdentity, AspenAccountStatus.ACTIVE, null, null);
  }
}
