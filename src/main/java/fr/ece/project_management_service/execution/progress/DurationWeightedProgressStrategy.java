package fr.ece.project_management_service.execution.progress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Stratégie de progression parente <strong>par défaut</strong> (OQ-009, remplaçable).
 *
 * <p>Règle provisoire : la progression effective d'une <strong>feuille</strong> est sa progression
 * réelle (0 si non renseignée) ; celle d'un <strong>parent</strong> est la moyenne <strong>pondérée
 * par la durée planifiée</strong> de ses enfants (poids unitaire si les durées sont absentes), afin
 * que les enfants les plus longs pèsent davantage. Le calcul est <strong>ascendant</strong> (les
 * enfants avant les parents). Résultat arrondi à 2 décimales (<em>half-up</em>).
 */
@Component
public class DurationWeightedProgressStrategy implements ProgressStrategy {

  private static final BigDecimal HUNDRED = new BigDecimal("100");

  @Override
  public Map<UUID, BigDecimal> computeEffectiveProgress(Input input) {
    Map<UUID, Node> byId = new LinkedHashMap<>();
    Map<UUID, List<UUID>> children = new LinkedHashMap<>();
    for (Node node : input.nodes()) {
      byId.put(node.workItemId(), node);
      children.computeIfAbsent(node.workItemId(), key -> new ArrayList<>());
    }
    for (Node node : input.nodes()) {
      if (node.parentId() != null && byId.containsKey(node.parentId())) {
        children.get(node.parentId()).add(node.workItemId());
      }
    }

    Map<UUID, BigDecimal> effective = new LinkedHashMap<>();
    for (Node node : input.nodes()) {
      compute(node.workItemId(), byId, children, effective);
    }
    return effective;
  }

  private BigDecimal compute(
      UUID id,
      Map<UUID, Node> byId,
      Map<UUID, List<UUID>> children,
      Map<UUID, BigDecimal> effective) {
    BigDecimal cached = effective.get(id);
    if (cached != null) {
      return cached;
    }
    Node node = byId.get(id);
    List<UUID> childIds = children.getOrDefault(id, List.of());
    BigDecimal result;
    if (childIds.isEmpty()) {
      result = node.ownProgress() == null ? BigDecimal.ZERO : clamp(node.ownProgress());
    } else {
      BigDecimal weightedSum = BigDecimal.ZERO;
      BigDecimal weightSum = BigDecimal.ZERO;
      for (UUID childId : childIds) {
        Node child = byId.get(childId);
        BigDecimal weight = weightOf(child);
        BigDecimal childProgress = compute(childId, byId, children, effective);
        weightedSum = weightedSum.add(childProgress.multiply(weight));
        weightSum = weightSum.add(weight);
      }
      result =
          weightSum.signum() == 0
              ? average(childIds, byId, children, effective)
              : weightedSum.divide(weightSum, 2, RoundingMode.HALF_UP);
    }
    result = clamp(result);
    effective.put(id, result);
    return result;
  }

  private BigDecimal average(
      List<UUID> childIds,
      Map<UUID, Node> byId,
      Map<UUID, List<UUID>> children,
      Map<UUID, BigDecimal> effective) {
    BigDecimal sum = BigDecimal.ZERO;
    for (UUID childId : childIds) {
      sum = sum.add(compute(childId, byId, children, effective));
    }
    return sum.divide(BigDecimal.valueOf(childIds.size()), 2, RoundingMode.HALF_UP);
  }

  private BigDecimal weightOf(Node node) {
    if (node.plannedDurationHours() == null || node.plannedDurationHours().signum() <= 0) {
      return BigDecimal.ONE;
    }
    return node.plannedDurationHours();
  }

  private BigDecimal clamp(BigDecimal value) {
    if (value.signum() < 0) {
      return BigDecimal.ZERO;
    }
    if (value.compareTo(HUNDRED) > 0) {
      return HUNDRED;
    }
    return value.setScale(2, RoundingMode.HALF_UP);
  }
}
