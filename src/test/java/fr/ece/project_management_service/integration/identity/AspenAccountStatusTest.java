package fr.ece.project_management_service.integration.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Analyse du statut de compte ASPEN : toute valeur non reconnue devient UNKNOWN (SEC-023). */
class AspenAccountStatusTest {

  @Test
  void parsesKnownStatusesRegardlessOfCaseAndWhitespace() {
    assertThat(AspenAccountStatus.parse("ACTIVE")).isEqualTo(AspenAccountStatus.ACTIVE);
    assertThat(AspenAccountStatus.parse(" inactive ")).isEqualTo(AspenAccountStatus.INACTIVE);
  }

  @Test
  void defaultsToUnknownForNullOrUnknownValues() {
    assertThat(AspenAccountStatus.parse(null)).isEqualTo(AspenAccountStatus.UNKNOWN);
    assertThat(AspenAccountStatus.parse("")).isEqualTo(AspenAccountStatus.UNKNOWN);
    assertThat(AspenAccountStatus.parse("PENDING")).isEqualTo(AspenAccountStatus.UNKNOWN);
  }

  @Test
  void onlyActiveAllowsAccess() {
    assertThat(AspenAccountStatus.ACTIVE.allowsAccess()).isTrue();
    assertThat(AspenAccountStatus.INACTIVE.allowsAccess()).isFalse();
    assertThat(AspenAccountStatus.UNKNOWN.allowsAccess()).isFalse();
  }
}
