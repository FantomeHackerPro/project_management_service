package fr.ece.project_management_service.finance.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Règles monétaires par défaut — arrondi half-up à 2 décimales (PMS-FIN-005, OQ-008). */
class HalfUpMoneyRoundingPolicyTest {

  private final HalfUpMoneyRoundingPolicy policy = new HalfUpMoneyRoundingPolicy();

  @Test
  void roundsHalfUpToTwoDecimals() {
    assertThat(policy.round(new BigDecimal("1.005"))).isEqualByComparingTo("1.01");
    assertThat(policy.round(new BigDecimal("1.004"))).isEqualByComparingTo("1.00");
    assertThat(policy.round(new BigDecimal("2.345"))).isEqualByComparingTo("2.35");
    assertThat(policy.round(new BigDecimal("2.344"))).isEqualByComparingTo("2.34");
  }

  @Test
  void normalizesScale() {
    assertThat(policy.round(new BigDecimal("10"))).isEqualByComparingTo("10.00");
    assertThat(policy.round(new BigDecimal("10.5")).scale()).isEqualTo(2);
  }

  @Test
  void rejectsNullAmount() {
    assertThatThrownBy(() -> policy.round(null)).isInstanceOf(IllegalArgumentException.class);
  }
}
