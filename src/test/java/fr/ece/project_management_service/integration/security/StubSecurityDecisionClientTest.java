package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Stub documenté du client Security : décision fixe, DENY par défaut (CON-008 / OQ-002). */
class StubSecurityDecisionClientTest {

  private static final SecurityDecisionRequest REQUEST =
      new SecurityDecisionRequest("actor", "project.read", "project", "p1", null, null, Map.of());

  @Test
  void returnsConfiguredDecision() {
    assertThat(new StubSecurityDecisionClient(SecurityDecision.ALLOW).decide(REQUEST))
        .isEqualTo(SecurityDecision.ALLOW);
  }

  @Test
  void fallsBackToDenyWhenConfiguredDecisionIsNull() {
    assertThat(new StubSecurityDecisionClient(null).decide(REQUEST))
        .isEqualTo(SecurityDecision.DENY);
  }
}
