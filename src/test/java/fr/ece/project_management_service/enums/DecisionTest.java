package fr.ece.project_management_service.enums;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Interprétation stricte de la décision Security : seule une valeur reconnue est exploitable. */
class DecisionTest {

  @Test
  void recognisesAllowAndDenyCaseInsensitively() {
    assertThat(Decision.fromValue("ALLOW")).contains(Decision.ALLOW);
    assertThat(Decision.fromValue(" allow ")).contains(Decision.ALLOW);
    assertThat(Decision.fromValue("deny")).contains(Decision.DENY);
  }

  @Test
  void treatsAbsentOrUnknownValueAsInvalid() {
    assertThat(Decision.fromValue(null)).isEmpty();
    assertThat(Decision.fromValue("")).isEmpty();
    assertThat(Decision.fromValue("MAYBE")).isEmpty();
  }
}
