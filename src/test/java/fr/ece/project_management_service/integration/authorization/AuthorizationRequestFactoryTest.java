package fr.ece.project_management_service.integration.authorization;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Construction de la demande d'autorisation depuis les faits métier (SEC-INT-F-005/F-010, PRD §6.2
 * et §9).
 */
class AuthorizationRequestFactoryTest {

  private static final String ACTION = "project.read";
  private static final String RESOURCE_TYPE = "PROJECT";

  private final AuthorizationRequestFactory factory = new AuthorizationRequestFactory();

  private AuthorizationDecisionRequest create(
      UUID organizationId, UUID projectId, Map<String, Object> attributes) {
    return factory.create(
        "asp-uuid-1", ACTION, RESOURCE_TYPE, null, organizationId, projectId, attributes);
  }

  @Test
  void prefersProjectScopeOverOrganizationScope() {
    UUID organizationId = UUID.randomUUID();
    UUID projectId = UUID.randomUUID();

    AuthorizationDecisionRequest request = create(organizationId, projectId, Map.of());

    assertThat(request.scopeType()).isEqualTo(ScopeType.PROJECT);
    assertThat(request.scopeId()).isEqualTo(projectId.toString());
  }

  @Test
  void usesOrganizationScopeWhenNoProjectContextIsProvided() {
    UUID organizationId = UUID.randomUUID();

    AuthorizationDecisionRequest request = create(organizationId, null, Map.of());

    assertThat(request.scopeType()).isEqualTo(ScopeType.ORGANIZATION);
    assertThat(request.scopeId()).isEqualTo(organizationId.toString());
  }

  @Test
  void usesPlatformScopeWithoutScopeIdWhenNoBusinessContextIsProvided() {
    AuthorizationDecisionRequest request = create(null, null, Map.of());

    // PRD §9 : action globale ⇒ scopeType=PLATFORM et scopeId omis.
    assertThat(request.scopeType()).isEqualTo(ScopeType.PLATFORM);
    assertThat(request.scopeId()).isNull();
  }

  @Test
  void convertsAttributesToContextAndDropsAbsentValues() {
    Map<String, Object> attributes = new LinkedHashMap<>();
    attributes.put("channel", "web");
    attributes.put("level", 3);
    attributes.put("optional", null);

    AuthorizationDecisionRequest request = create(null, null, attributes);

    // PRD §6.2 : le contexte est un objet <string,string> ; les valeurs absentes sont écartées.
    assertThat(request.context()).containsOnlyKeys("channel", "level");
    assertThat(request.context()).containsEntry("channel", "web").containsEntry("level", "3");
  }

  @Test
  void keepsContextEmptyWhenNoAttributeIsProvided() {
    assertThat(create(null, null, null).context()).isEmpty();
  }
}
