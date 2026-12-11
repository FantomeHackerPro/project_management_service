package fr.ece.project_management_service.integration.security.dto.request;

import fr.ece.project_management_service.enums.ScopeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Demande d'autorisation adressée à Security Service (PRD §6.2 / SEC-INT-F-005 / F-010).
 *
 * <p>Le corps JSON est <strong>exactement</strong> le schéma décrit au PRD §6.2 : aucun champ
 * supplémentaire n'est ajouté (le service appelant est déduit du JWT côté Security — PRD §10,
 * jamais de champ {@code clientService}).
 *
 * <p>Règles de construction (PRD §2) : {@code actorId} provient d'un claim validé (jamais du
 * frontend) ; {@code resourceType}, {@code resourceId}, {@code scopeType} et {@code scopeId} sont
 * construits à partir des données détenues par le PMS ; {@code context} reste minimal et ne
 * contient aucune donnée sensible.
 *
 * <p>La cohérence {@code scopeType}/{@code scopeId} (obligatoire pour ORGANIZATION/PROJECT,
 * interdit pour PLATFORM — PRD §6.2) est vérifiée dès la construction : une demande incohérente
 * échoue immédiatement plutôt que d'être envoyée à Security (BP-004, « échouer vite »).
 *
 * @param actorId identifiant stable de l'acteur authentifié (claim validé, max 128)
 * @param action action soumise à autorisation (code du catalogue, max 128)
 * @param resourceType type de ressource visée (max 64, facultatif)
 * @param resourceId identifiant de la ressource visée (max 128, facultatif)
 * @param scopeType portée de l'autorisation (facultative si aucune portée ne s'applique)
 * @param scopeId identifiant de la portée (obligatoire pour ORGANIZATION/PROJECT)
 * @param context contexte complémentaire fiable et minimal (jamais de secret)
 */
public record AuthorizationDecisionRequest(
    @NotBlank @Size(max = 128) String actorId,
    @NotBlank @Size(max = 128) String action,
    @Size(max = 64) String resourceType,
    @Size(max = 128) String resourceId,
    ScopeType scopeType,
    @Size(max = 128) String scopeId,
    Map<String, String> context) {

  public AuthorizationDecisionRequest {
    context = context == null ? Map.of() : Map.copyOf(context);
    if (scopeType != null && scopeType.requiresScopeId() && isBlank(scopeId)) {
      throw new IllegalArgumentException(
          "scopeId est obligatoire pour la portée " + scopeType + " (PRD §6.2).");
    }
    if (scopeType == ScopeType.PLATFORM && !isBlank(scopeId)) {
      throw new IllegalArgumentException(
          "scopeId est interdit pour la portée PLATFORM (PRD §6.2).");
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
