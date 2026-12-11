package fr.ece.project_management_service.integration.security.dto.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.ece.project_management_service.enums.ScopeType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Demande d'autorisation PRD §6.2 (SEC-INT-F-005 / F-010) : bornes de longueur des champs,
 * cohérence {@code scopeType}/{@code scopeId} et contexte minimal, fiable et immuable.
 */
class AuthorizationDecisionRequestTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  private static AuthorizationDecisionRequest request(
      String actorId, String action, ScopeType scopeType, String scopeId) {
    return new AuthorizationDecisionRequest(
        actorId, action, "PROJECT", "p-1", scopeType, scopeId, Map.of("channel", "web"));
  }

  @Test
  void acceptsAWellFormedRequest() {
    assertThat(validator.validate(request("asp-1", "project.read", ScopeType.PROJECT, "p-1")))
        .isEmpty();
  }

  @Test
  void rejectsBlankActorIdOrAction() {
    assertThat(validator.validate(request("  ", "project.read", ScopeType.PROJECT, "p-1")))
        .isNotEmpty();
    assertThat(validator.validate(request("asp-1", "", ScopeType.PROJECT, "p-1"))).isNotEmpty();
  }

  @Test
  void rejectsFieldsExceedingPrdMaximumLengths() {
    assertThat(validator.validate(request("a".repeat(129), "project.read", ScopeType.PROJECT, "p")))
        .isNotEmpty();
    assertThat(validator.validate(request("asp-1", "a".repeat(129), ScopeType.PROJECT, "p")))
        .isNotEmpty();
    assertThat(
            validator.validate(
                new AuthorizationDecisionRequest(
                    "asp-1",
                    "project.read",
                    "R".repeat(65),
                    "p-1",
                    ScopeType.PROJECT,
                    "p-1",
                    Map.of())))
        .isNotEmpty();
    assertThat(
            validator.validate(
                new AuthorizationDecisionRequest(
                    "asp-1",
                    "project.read",
                    "PROJECT",
                    "p-1",
                    ScopeType.PROJECT,
                    "s".repeat(129),
                    Map.of())))
        .isNotEmpty();
  }

  @Test
  void requiresScopeIdForOrganizationAndProject() {
    assertThatThrownBy(() -> request("asp-1", "project.read", ScopeType.PROJECT, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> request("asp-1", "organization.read", ScopeType.ORGANIZATION, " "))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void forbidsScopeIdForPlatformScope() {
    assertThatThrownBy(() -> request("asp-1", "organization.create", ScopeType.PLATFORM, "x"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void defaultsAndProtectsTheContext() {
    AuthorizationDecisionRequest noContext =
        new AuthorizationDecisionRequest(
            "asp-1", "project.read", "PROJECT", "p-1", ScopeType.PROJECT, "p-1", null);

    assertThat(noContext.context()).isEmpty();
    assertThatThrownBy(() -> noContext.context().put("k", "v"))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
