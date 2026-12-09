package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Analyse des décisions Security : toute valeur non reconnue devient DENY (SEC-019 / KCB-014). */
class SecurityDecisionTest {

  @Test
  void parsesKnownDecisionsRegardlessOfCaseAndWhitespace() {
    assertThat(SecurityDecision.parse("ALLOW")).isEqualTo(SecurityDecision.ALLOW);
    assertThat(SecurityDecision.parse(" allow ")).isEqualTo(SecurityDecision.ALLOW);
    assertThat(SecurityDecision.parse("Deny")).isEqualTo(SecurityDecision.DENY);
  }

  @Test
  void defaultsToDenyForNullUnknownOrEmptyValues() {
    assertThat(SecurityDecision.parse(null)).isEqualTo(SecurityDecision.DENY);
    assertThat(SecurityDecision.parse("")).isEqualTo(SecurityDecision.DENY);
    assertThat(SecurityDecision.parse("MAYBE")).isEqualTo(SecurityDecision.DENY);
  }
}
