package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Stub documenté du client Security : décision fixe, refus par défaut (CON-008 / OQ-002,
 * SEC-INT-F-008).
 */
class StubSecurityServiceClientTest {

  private static AuthorizationDecisionRequest request() {
    return new AuthorizationDecisionRequest(
        "asp-uuid-1",
        "organization.read",
        "ORGANIZATION",
        "org-1",
        ScopeType.ORGANIZATION,
        "org-1",
        Map.of());
  }

  @Test
  void returnsConfiguredDecision() {
    assertThat(new StubSecurityServiceClient(Decision.ALLOW).decide(request()))
        .isEqualTo(Decision.ALLOW);
    assertThat(new StubSecurityServiceClient(Decision.DENY).decide(request()))
        .isEqualTo(Decision.DENY);
  }

  @Test
  void defaultsToDenyWhenDecisionIsNull() {
    assertThat(new StubSecurityServiceClient(null).decide(request())).isEqualTo(Decision.DENY);
  }
}
