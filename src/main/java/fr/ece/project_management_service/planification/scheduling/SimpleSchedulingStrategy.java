package fr.ece.project_management_service.planification.scheduling;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implémentation provisoire de {@link SchedulingStrategy} (PMS-PLAN-007/009, OQ-006).
 *
 * <p>Algorithme : propagation <strong>avant</strong> des contraintes de dépendance (FS/SS/FF/SF
 * avec décalage), puis propagation <strong>arrière</strong> pour estimer la marge de chaque
 * activité. Le <strong>chemin critique</strong> est l'ensemble des activités dont la marge totale
 * est nulle.
 *
 * <p>La stratégie est une fonction pure : elle ne persiste rien. Les algorithmes exacts n'étant pas
 * fixés par le PRD (OQ-006), cette classe peut être remplacée sans impacter les services. La durée
 * est exprimée en <strong>heures</strong> (convention provisoire).
 */
@Component
public class SimpleSchedulingStrategy implements SchedulingStrategy {

  private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);

  @Override
  public Outcome schedule(Input input) {
    Instant projectStart = input.projectStart() == null ? Instant.now() : input.projectStart();
    Map<UUID, Activity> activities = new LinkedHashMap<>();
    for (Activity activity : input.activities()) {
      activities.put(activity.workItemId(), activity);
    }

    Map<UUID, List<Dependency>> predecessors = new HashMap<>();
    Map<UUID, List<Dependency>> successors = new HashMap<>();
    for (Dependency dependency : input.dependencies()) {
      if (!activities.containsKey(dependency.predecessorId())
          || !activities.containsKey(dependency.successorId())) {
        continue;
      }
      predecessors
          .computeIfAbsent(dependency.successorId(), key -> new ArrayList<>())
          .add(dependency);
      successors
          .computeIfAbsent(dependency.predecessorId(), key -> new ArrayList<>())
          .add(dependency);
    }
    Map<UUID, Constraint> constraintByActivity = new HashMap<>();
    for (Constraint constraint : input.constraints()) {
      if (activities.containsKey(constraint.workItemId())) {
        constraintByActivity.put(constraint.workItemId(), constraint);
      }
    }

    List<String> warnings = new ArrayList<>();
    List<UUID> order = topologicalOrder(activities.keySet(), predecessors, successors, warnings);

    Map<UUID, Instant> earliestStart = new HashMap<>();
    Map<UUID, Instant> earliestFinish = new HashMap<>();
    forwardPass(
        order,
        activities,
        predecessors,
        constraintByActivity,
        projectStart,
        earliestStart,
        earliestFinish,
        warnings);

    Instant projectFinish =
        earliestFinish.values().stream().max(Instant::compareTo).orElse(projectStart);
    Map<UUID, Instant> latestStart =
        backwardPass(order, activities, successors, projectFinish, earliestStart, earliestFinish);

    List<Schedule> schedules = new ArrayList<>();
    List<UUID> criticalPath = new ArrayList<>();
    for (UUID id : order) {
      Instant start = earliestStart.get(id);
      Instant finish = earliestFinish.get(id);
      schedules.add(new Schedule(id, start, finish));
      Instant latest = latestStart.getOrDefault(id, start);
      if (!latest.isAfter(start)) {
        criticalPath.add(id);
      }
    }
    return new Outcome(schedules, criticalPath, warnings);
  }

  private void forwardPass(
      List<UUID> order,
      Map<UUID, Activity> activities,
      Map<UUID, List<Dependency>> predecessors,
      Map<UUID, Constraint> constraintByActivity,
      Instant projectStart,
      Map<UUID, Instant> earliestStart,
      Map<UUID, Instant> earliestFinish,
      List<String> warnings) {
    for (UUID id : order) {
      Duration duration = durationOf(activities.get(id).durationHours());
      Instant start = projectStart;
      for (Dependency dependency : predecessors.getOrDefault(id, List.of())) {
        Instant predStart = earliestStart.getOrDefault(dependency.predecessorId(), projectStart);
        Instant predFinish = earliestFinish.getOrDefault(dependency.predecessorId(), predStart);
        Duration lag = durationOf(dependency.lagHours());
        switch (dependency.type()) {
          case FS -> start = max(start, predFinish.plus(lag));
          case SS -> start = max(start, predStart.plus(lag));
          case FF -> start = max(start, predFinish.plus(lag).minus(duration));
          case SF -> start = max(start, predStart.plus(lag).minus(duration));
        }
      }
      Constraint constraint = constraintByActivity.get(id);
      if (constraint != null) {
        switch (constraint.type()) {
          case START_NO_EARLIER_THAN -> start = max(start, constraint.constraintDate());
          case FINISH_NO_EARLIER_THAN ->
              start = max(start, constraint.constraintDate().minus(duration));
          case START_NO_LATER_THAN -> {
            if (start.isAfter(constraint.constraintDate())) {
              warnings.add(
                  "Contrainte « au plus tard » (début) non satisfaite pour l'activité " + id + ".");
            }
          }
          case FINISH_NO_LATER_THAN -> {
            if (start.plus(duration).isAfter(constraint.constraintDate())) {
              warnings.add(
                  "Contrainte « au plus tard » (fin) non satisfaite pour l'activité " + id + ".");
            }
          }
          case ALAP ->
              warnings.add(
                  "Contrainte ALAP non prise en charge par la stratégie provisoire (activité "
                      + id
                      + ").");
          case ASAP -> {}
        }
      }
      earliestStart.put(id, start);
      earliestFinish.put(id, start.plus(duration));
    }
  }

  private Map<UUID, Instant> backwardPass(
      List<UUID> order,
      Map<UUID, Activity> activities,
      Map<UUID, List<Dependency>> successors,
      Instant projectFinish,
      Map<UUID, Instant> earliestStart,
      Map<UUID, Instant> earliestFinish) {
    Map<UUID, Instant> latestFinish = new HashMap<>();
    Map<UUID, Instant> latestStart = new HashMap<>();
    List<UUID> reverse = new ArrayList<>(order);
    Collections.reverse(reverse);
    for (UUID id : reverse) {
      Duration duration = durationOf(activities.get(id).durationHours());
      Instant finish = projectFinish;
      Instant start = finish.minus(duration);
      for (Dependency dependency : successors.getOrDefault(id, List.of())) {
        Instant succStart = latestStart.getOrDefault(dependency.successorId(), projectFinish);
        Instant succFinish = latestFinish.getOrDefault(dependency.successorId(), projectFinish);
        Duration lag = durationOf(dependency.lagHours());
        switch (dependency.type()) {
          case FS -> finish = min(finish, succStart.minus(lag));
          case SS -> start = min(start, succStart.minus(lag));
          case FF -> finish = min(finish, succFinish.minus(lag));
          case SF -> start = min(start, succFinish.minus(lag));
        }
      }
      if (start.plus(duration).isBefore(finish)) {
        finish = start.plus(duration);
      }
      latestFinish.put(id, finish);
      latestStart.put(id, finish.minus(duration));
    }
    return latestStart;
  }

  /**
   * Ordonnancement topologique (Kahn). En cas de cycle résiduel (défensif — CON-004 l'interdit),
   * les nœuds restants sont ajoutés dans un ordre arbitraire et un avertissement est émis.
   */
  private List<UUID> topologicalOrder(
      Set<UUID> nodes,
      Map<UUID, List<Dependency>> predecessors,
      Map<UUID, List<Dependency>> successors,
      List<String> warnings) {
    Map<UUID, Integer> indegree = new HashMap<>();
    for (UUID node : nodes) {
      indegree.put(node, predecessors.getOrDefault(node, List.of()).size());
    }
    Deque<UUID> queue = new ArrayDeque<>();
    for (UUID node : nodes) {
      if (indegree.get(node) == 0) {
        queue.add(node);
      }
    }
    List<UUID> order = new ArrayList<>();
    while (!queue.isEmpty()) {
      UUID current = queue.poll();
      order.add(current);
      for (Dependency dependency : successors.getOrDefault(current, List.of())) {
        UUID next = dependency.successorId();
        int remaining = indegree.merge(next, -1, Integer::sum);
        if (remaining == 0) {
          queue.add(next);
        }
      }
    }
    if (order.size() < nodes.size()) {
      warnings.add("Cycle de dépendances détecté lors du calcul : ordre partiel appliqué.");
      for (UUID node : nodes) {
        if (!order.contains(node)) {
          order.add(node);
        }
      }
    }
    return order;
  }

  private static Duration durationOf(BigDecimal hours) {
    if (hours == null || hours.signum() == 0) {
      return Duration.ZERO;
    }
    long seconds = hours.multiply(SECONDS_PER_HOUR).setScale(0, RoundingMode.HALF_UP).longValue();
    return Duration.ofSeconds(seconds);
  }

  private static Instant max(Instant left, Instant right) {
    return left.isAfter(right) ? left : right;
  }

  private static Instant min(Instant left, Instant right) {
    return left.isBefore(right) ? left : right;
  }
}
