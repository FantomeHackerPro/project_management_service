package fr.ece.project_management_service.integration.authorization;

import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Construit la demande d'autorisation transmise au Security Service à partir des <strong>faits
 * métier</strong> du PMS (SEC-INT-F-005).
 *
 * <p>La portée ({@code scopeType}/{@code scopeId}) et les identifiants de ressource proviennent
 * exclusivement des données contrôlées par le PMS : rien n'est repris tel quel d'une entrée cliente
 * (PRD §9). Conformément au PRD §6.2 : le projet prime sur l'organisation, l'absence de contexte
 * métier correspond à une portée {@code PLATFORM} (sans {@code scopeId}), et le contexte
 * d'évaluation est un objet {@code <string,string>} qui ne contient que les attributs nécessaires à
 * la décision (SEC-INT-F-010).
 */
@Component
public class AuthorizationRequestFactory {

  /** Construit la demande PRD §6.2 correspondant à une opération métier protégée. */
  public AuthorizationDecisionRequest create(
      String actorId,
      String action,
      String resourceType,
      String resourceId,
      UUID organizationId,
      UUID projectId,
      Map<String, Object> attributes) {
    return new AuthorizationDecisionRequest(
        actorId,
        action,
        resourceType,
        resourceId,
        scopeType(organizationId, projectId),
        scopeId(organizationId, projectId),
        context(attributes));
  }

  /** Le projet prime sur l'organisation ; sans contexte métier, la portée est plateforme. */
  private static ScopeType scopeType(UUID organizationId, UUID projectId) {
    if (projectId != null) {
      return ScopeType.PROJECT;
    }
    if (organizationId != null) {
      return ScopeType.ORGANIZATION;
    }
    return ScopeType.PLATFORM;
  }

  /** Identifiant de portée associé : interdit pour {@link ScopeType#PLATFORM} (PRD §6.2). */
  private static String scopeId(UUID organizationId, UUID projectId) {
    if (projectId != null) {
      return projectId.toString();
    }
    return organizationId == null ? null : organizationId.toString();
  }

  /** Convertit les attributs d'évaluation en contexte {@code <string,string>} (PRD §6.2). */
  private static Map<String, String> context(Map<String, Object> attributes) {
    if (attributes == null || attributes.isEmpty()) {
      return Map.of();
    }
    Map<String, String> context = new LinkedHashMap<>();
    attributes.forEach(
        (key, value) -> {
          if (key != null && value != null) {
            context.put(key, String.valueOf(value));
          }
        });
    return context;
  }
}
