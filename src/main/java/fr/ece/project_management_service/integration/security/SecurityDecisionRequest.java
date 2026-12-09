package fr.ece.project_management_service.integration.security;

import java.util.Map;
import java.util.UUID;

/**
 * Demande de décision d'autorisation contextuelle adressée à Security Service (PMS §8.2).
 *
 * <p>Le PMS fournit l'identité de l'acteur, l'action, la ressource visée, le contexte
 * organisation/projet et les attributs nécessaires à l'évaluation.
 *
 * <p><strong>Contrat non finalisé</strong> (CON-008 / OQ-002) : les noms de champs et la
 * sérialisation JSON restent provisoires jusqu'à validation d'une spécification interservices
 * commune.
 *
 * @param actorUserId identifiant de l'acteur authentifié
 * @param action action soumise à autorisation (valeur libre, contrat à valider)
 * @param resourceType type de ressource visée (valeur libre, contrat à valider)
 * @param resourceId identifiant de la ressource visée (peut être {@code null})
 * @param organizationId contexte organisation (peut être {@code null})
 * @param projectId contexte projet (peut être {@code null})
 * @param attributes attributs complémentaires d'évaluation (jamais de secret)
 */
public record SecurityDecisionRequest(
    String actorUserId,
    String action,
    String resourceType,
    String resourceId,
    UUID organizationId,
    UUID projectId,
    Map<String, Object> attributes) {

  public SecurityDecisionRequest {
    attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
  }
}
