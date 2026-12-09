package fr.ece.project_management_service.execution.status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.ExecutionStatus;
import org.junit.jupiter.api.Test;

/** Transitions d'état d'exécution (PMS-EXEC-001). */
class ExecutionStatusTransitionsTest {

  @Test
  void initialisationAllowsNonTerminalStates() {
    assertThat(ExecutionStatusTransitions.isAllowed(null, ExecutionStatus.TODO)).isTrue();
    assertThat(ExecutionStatusTransitions.isAllowed(null, ExecutionStatus.IN_PROGRESS)).isTrue();
    assertThat(ExecutionStatusTransitions.isAllowed(null, ExecutionStatus.BLOCKED)).isTrue();
    assertThat(ExecutionStatusTransitions.isAllowed(null, ExecutionStatus.DONE)).isFalse();
  }

  @Test
  void todoCanStartButNotFinishDirectly() {
    assertThat(
            ExecutionStatusTransitions.isAllowed(ExecutionStatus.TODO, ExecutionStatus.IN_PROGRESS))
        .isTrue();
    assertThat(ExecutionStatusTransitions.isAllowed(ExecutionStatus.TODO, ExecutionStatus.DONE))
        .isFalse();
  }

  @Test
  void inProgressCanComplete() {
    assertThat(
            ExecutionStatusTransitions.isAllowed(ExecutionStatus.IN_PROGRESS, ExecutionStatus.DONE))
        .isTrue();
  }

  @Test
  void doneIsTerminal() {
    assertThat(ExecutionStatusTransitions.isAllowed(ExecutionStatus.DONE, ExecutionStatus.DONE))
        .isTrue();
    assertThat(
            ExecutionStatusTransitions.isAllowed(ExecutionStatus.DONE, ExecutionStatus.IN_PROGRESS))
        .isFalse();
  }

  @Test
  void requireTransitionRejectsInvalidTransition() {
    assertThatThrownBy(
            () ->
                ExecutionStatusTransitions.requireTransition(
                    ExecutionStatus.TODO, ExecutionStatus.DONE))
        .isInstanceOf(BusinessRuleViolationException.class);

    ExecutionStatusTransitions.requireTransition(ExecutionStatus.TODO, ExecutionStatus.IN_PROGRESS);
  }
}
