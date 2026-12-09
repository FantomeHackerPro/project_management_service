package fr.ece.project_management_service.reporting.services;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.projet.services.ProjectService;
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

  public ReportingAuthorization(ProjectService projectService, CurrentActor currentActor) {
    this.projectService = projectService;
    this.currentActor = currentActor;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /** Exige que l'acteur ait accès au projet — sinon 403 (fail closed). */
  public void requireProjectAccess(UUID projectId) {
    if (!projectService.isAccessible(projectId, actorId())) {
      throw new AccessDeniedException("Accès refusé à ce projet.");
    }
  }
}
