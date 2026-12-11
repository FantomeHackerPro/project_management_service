package fr.ece.project_management_service.enums;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Vérifie les valeurs des énumérations partagées fixées par les exigences (ARC-003).
 *
 * <p>Les valeurs provisoires (statuts, types) sont validées : présence et exhaustivité de la liste
 * de constantes. Leur sémantique reste à confirmer (OQ-005).
 */
class SharedEnumsTest {

  private static final List<Class<? extends Enum<?>>> SHARED_ENUMS =
      List.of(
          OrganizationStatus.class,
          InvitationStatus.class,
          MembershipStatus.class,
          ProjectStatus.class,
          WorkItemType.class,
          DependencyType.class,
          CalendarScope.class,
          ConstraintType.class,
          ResourceType.class,
          BudgetType.class,
          CostCategory.class,
          ExecutionStatus.class,
          AuditAction.class,
          Decision.class,
          ScopeType.class);

  @Test
  void everySharedEnumDeclaresAtLeastOneConstant() {
    assertThat(SHARED_ENUMS).hasSize(15);
    for (Class<? extends Enum<?>> type : SHARED_ENUMS) {
      assertThat(type.getEnumConstants()).as(type.getSimpleName()).isNotEmpty();
    }
  }

  @Test
  void dependencyTypesMatchTheFourRelationshipsMandatedByThePrd() {
    assertThat(Arrays.stream(DependencyType.values()).map(Enum::name))
        .containsExactly("FS", "SS", "FF", "SF");
  }

  @Test
  void calendarScopesMatchTheThreeScopesMandatedByThePrd() {
    assertThat(Arrays.stream(CalendarScope.values()).map(Enum::name))
        .containsExactly("PROJECT", "TEAM", "RESOURCE");
  }
}
