package fr.ece.project_management_service.execution.progress;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.execution.progress.ProgressStrategy.Input;
import fr.ece.project_management_service.execution.progress.ProgressStrategy.Node;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Calcul de la progression d'un parent par pondération des durées de ses enfants. */
class DurationWeightedProgressStrategyTest {

  private final DurationWeightedProgressStrategy strategy = new DurationWeightedProgressStrategy();

  @Test
  void leafProgressIsReturnedAsIs() {
    UUID leaf = UUID.randomUUID();
    Map<UUID, BigDecimal> result =
        strategy.computeEffectiveProgress(
            new Input(List.of(new Node(leaf, null, new BigDecimal("8"), new BigDecimal("40")))));

    assertThat(result.get(leaf)).isEqualByComparingTo("40.00");
  }

  @Test
  void leafWithoutUpdateIsZero() {
    UUID leaf = UUID.randomUUID();
    Map<UUID, BigDecimal> result =
        strategy.computeEffectiveProgress(
            new Input(List.of(new Node(leaf, null, new BigDecimal("8"), null))));

    assertThat(result.get(leaf)).isEqualByComparingTo("0.00");
  }

  @Test
  void parentProgressIsWeightedByChildDuration() {
    UUID parent = UUID.randomUUID();
    UUID shortChild = UUID.randomUUID();
    UUID longChild = UUID.randomUUID();
    Map<UUID, BigDecimal> result =
        strategy.computeEffectiveProgress(
            new Input(
                List.of(
                    new Node(parent, null, null, null),
                    new Node(shortChild, parent, new BigDecimal("1"), new BigDecimal("100")),
                    new Node(longChild, parent, new BigDecimal("3"), new BigDecimal("0")))));

    // (100 * 1 + 0 * 3) / 4 = 25
    assertThat(result.get(parent)).isEqualByComparingTo("25.00");
  }

  @Test
  void missingDurationDefaultsToOne() {
    UUID parent = UUID.randomUUID();
    UUID child1 = UUID.randomUUID();
    UUID child2 = UUID.randomUUID();
    Map<UUID, BigDecimal> result =
        strategy.computeEffectiveProgress(
            new Input(
                List.of(
                    new Node(parent, null, null, null),
                    new Node(child1, parent, null, new BigDecimal("50")),
                    new Node(child2, parent, null, new BigDecimal("100")))));

    assertThat(result.get(parent)).isEqualByComparingTo("75.00");
  }
}
