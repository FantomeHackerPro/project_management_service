package fr.ece.project_management_service.planification.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.enums.ConstraintType;
import fr.ece.project_management_service.enums.DependencyType;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Activity;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Constraint;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Dependency;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Input;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Outcome;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy.Schedule;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Calculs de la stratégie provisoire de planification (PMS-PLAN-007/009, OQ-006). */
class SimpleSchedulingStrategyTest {

  private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

  private final SimpleSchedulingStrategy strategy = new SimpleSchedulingStrategy();

  private static Activity activity(UUID id, long hours) {
    return new Activity(id, BigDecimal.valueOf(hours), null, null);
  }

  private static Map<UUID, Schedule> byId(Outcome outcome) {
    return outcome.activities().stream()
        .collect(Collectors.toMap(Schedule::workItemId, Function.identity()));
  }

  @Test
  void finishToStartChainsSuccessorAfterPredecessor() {
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    Input input =
        new Input(
            UUID.randomUUID(),
            START,
            List.of(activity(a, 8), activity(b, 4)),
            List.of(new Dependency(a, b, DependencyType.FS, BigDecimal.ZERO)),
            List.of());

    Map<UUID, Schedule> schedules = byId(strategy.schedule(input));

    assertThat(schedules.get(a).plannedStart()).isEqualTo(START);
    assertThat(schedules.get(a).plannedEnd()).isEqualTo(START.plus(Duration.ofHours(8)));
    assertThat(schedules.get(b).plannedStart()).isEqualTo(START.plus(Duration.ofHours(8)));
    assertThat(schedules.get(b).plannedEnd()).isEqualTo(START.plus(Duration.ofHours(12)));
  }

  @Test
  void startToStartAlignsStarts() {
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    Input input =
        new Input(
            UUID.randomUUID(),
            START,
            List.of(activity(a, 8), activity(b, 4)),
            List.of(new Dependency(a, b, DependencyType.SS, BigDecimal.ZERO)),
            List.of());

    Map<UUID, Schedule> schedules = byId(strategy.schedule(input));

    assertThat(schedules.get(b).plannedStart()).isEqualTo(schedules.get(a).plannedStart());
  }

  @Test
  void finishToFinishAlignsFinishes() {
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    Input input =
        new Input(
            UUID.randomUUID(),
            START,
            List.of(activity(a, 8), activity(b, 4)),
            List.of(new Dependency(a, b, DependencyType.FF, BigDecimal.ZERO)),
            List.of());

    Map<UUID, Schedule> schedules = byId(strategy.schedule(input));

    assertThat(schedules.get(b).plannedEnd()).isEqualTo(schedules.get(a).plannedEnd());
  }

  @Test
  void linearChainIsFullyCritical() {
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    Input input =
        new Input(
            UUID.randomUUID(),
            START,
            List.of(activity(a, 8), activity(b, 4)),
            List.of(new Dependency(a, b, DependencyType.FS, BigDecimal.ZERO)),
            List.of());

    Outcome outcome = strategy.schedule(input);

    assertThat(outcome.criticalPath()).containsExactlyInAnyOrder(a, b);
  }

  @Test
  void warnsWhenNoLaterThanConstraintCannotHold() {
    UUID a = UUID.randomUUID();
    Input input =
        new Input(
            UUID.randomUUID(),
            START,
            List.of(activity(a, 8)),
            List.of(),
            List.of(
                new Constraint(
                    a, ConstraintType.START_NO_LATER_THAN, START.minus(Duration.ofHours(1)))));

    Outcome outcome = strategy.schedule(input);

    assertThat(outcome.warnings()).isNotEmpty();
  }
}
