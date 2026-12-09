package fr.ece.project_management_service.execution.status;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.ExecutionStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Machine à états des transitions d'exécution (PMS-EXEC-001).
 *
 * <p>Seules les transitions listées sont autorisées ; toute transition invalide lève une violation
 * de règle métier (422). Les valeurs de {@link ExecutionStatus} sont <strong> provisoires</strong>
 * (OQ-005) : le tableau ci-dessous est le point unique à réviser lors de l'arbitrage des statuts.
 *
 * <p>Une activité sans mise à jour préalable ({@code from == null}) peut être initialisée dans un
 * état non terminal ({@code TODO}, {@code IN_PROGRESS} ou {@code BLOCKED}) ; {@code DONE} ne peut
 * être atteint qu'après un passage en {@code IN_PROGRESS}.
 */
public final class ExecutionStatusTransitions {

  private static final Map<ExecutionStatus, Set<ExecutionStatus>> ALLOWED =
      new EnumMap<>(ExecutionStatus.class);

  static {
    ALLOWED.put(
        ExecutionStatus.TODO,
        EnumSet.of(ExecutionStatus.TODO, ExecutionStatus.IN_PROGRESS, ExecutionStatus.BLOCKED));
    ALLOWED.put(
        ExecutionStatus.IN_PROGRESS,
        EnumSet.of(ExecutionStatus.IN_PROGRESS, ExecutionStatus.BLOCKED, ExecutionStatus.DONE));
    ALLOWED.put(
        ExecutionStatus.BLOCKED,
        EnumSet.of(ExecutionStatus.BLOCKED, ExecutionStatus.IN_PROGRESS, ExecutionStatus.TODO));
    ALLOWED.put(ExecutionStatus.DONE, EnumSet.of(ExecutionStatus.DONE));
  }

  private static final Set<ExecutionStatus> INITIAL =
      EnumSet.of(ExecutionStatus.TODO, ExecutionStatus.IN_PROGRESS, ExecutionStatus.BLOCKED);

  private ExecutionStatusTransitions() {}

  /** Indique si la transition {@code from → to} est autorisée. */
  public static boolean isAllowed(ExecutionStatus from, ExecutionStatus to) {
    if (to == null) {
      return false;
    }
    if (from == null) {
      return INITIAL.contains(to);
    }
    return ALLOWED.getOrDefault(from, EnumSet.noneOf(ExecutionStatus.class)).contains(to);
  }

  /** Exige une transition valide, sinon 422 (PMS-EXEC-001). */
  public static void requireTransition(ExecutionStatus from, ExecutionStatus to) {
    if (!isAllowed(from, to)) {
      String origin = from == null ? "AUCUN" : from.name();
      throw new BusinessRuleViolationException(
          "Transition de statut d'exécution interdite : " + origin + " → " + to + ".");
    }
  }
}
