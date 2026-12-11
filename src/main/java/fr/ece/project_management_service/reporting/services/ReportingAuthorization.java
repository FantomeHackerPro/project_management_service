package fr.ece.project_management_service.reporting.services;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.projet.services.ProjectService;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code reporting} (SEC-016/017, PMS-REP-001/003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}) — jamais par accès direct aux repositories des
 * autres modules (ARC-012). Les indicateurs et vues de reporting sont donc intrinsèquement
 * <strong>scopés</strong> au projet autorisé ; les filtres ne peuvent pas élargir ce périmètre.
 */
@Component
public class ReportingAuthorization {

  private final ProjectService projectService;
  private final CurrentActor currentActor;
  private final AuthorizationService authorizationService;

  public ReportingAuthorization(
      ProjectService projectService,
      CurrentActor currentActor,
      AuthorizationService authorizationService) {
    this.projectService = projectService;
    this.currentActor = currentActor;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code reporting}.
   *
   * <p>Le maillon 3 (accès projet) est porté par {@link #requireProjectAccess}, appliqué
   * <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code reporting.read})
   * @param resourceType type de ressource visée (par ex. {@code REPORTING_DASHBOARD})
   * @param resourceId identifiant de la ressource visée (peut être {@code null})
   * @param projectId contexte projet
   */
  public void requireAuthorized(
      String action, String resourceType, String resourceId, UUID projectId) {
    authorizationService.requirePermission(
        action, resourceType, resourceId, null, projectId, Map.of());
  }

  /** Exige que l'acteur ait accès au projet — sinon 403 (fail closed). */
  public void requireProjectAccess(UUID projectId) {
    if (!projectService.isAccessible(projectId, actorId())) {
      throw new AccessDeniedException("Accès refusé à ce projet.");
    }
  }
}
