package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.integration.identity.AspenAccountStatus;
import fr.ece.project_management_service.integration.identity.IdentityProfile;
import org.junit.jupiter.api.Test;

/**
 * Résolution de l'{@code actorId} : identifiant métier ASPEN préféré, repli déterministe sur le
 * sujet authentifié (SEC-INT-F-004, IT-007, OPEN-01).
 */
class IdentityActorIdResolverTest {

  private final IdentityActorIdResolver resolver = new IdentityActorIdResolver();

  @Test
  void prefersAspenBusinessIdentityFromIdentityCorrespondence() {
    IdentityProfile profile =
        new IdentityProfile("sub-1", "asp-uuid-1", AspenAccountStatus.ACTIVE, null, null);

    assertThat(resolver.resolve("sub-1", profile)).isEqualTo("asp-uuid-1");
  }

  @Test
  void fallsBackToAuthenticatedSubjectWhenCorrespondenceIsNotExposed() {
    IdentityProfile profile =
        new IdentityProfile("sub-1", null, AspenAccountStatus.ACTIVE, null, null);

    assertThat(resolver.resolve("sub-1", profile)).isEqualTo("sub-1");
  }

  @Test
  void fallsBackToAuthenticatedSubjectWhenCorrespondenceIsBlank() {
    IdentityProfile profile =
        new IdentityProfile("sub-1", "  ", AspenAccountStatus.ACTIVE, null, null);

    assertThat(resolver.resolve("sub-1", profile)).isEqualTo("sub-1");
  }

  @Test
  void neverUsesAnythingElseThanTheValidatedSubjectWhenProfileIsAbsent() {
    // Aucune valeur d'origine frontend n'est lue : seul le sujet du JWT validé est utilisé.
    assertThat(resolver.resolve("sub-1", null)).isEqualTo("sub-1");
  }
}
