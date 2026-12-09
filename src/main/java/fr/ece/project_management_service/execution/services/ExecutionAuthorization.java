package fr.ece.project_management_service.execution.services;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code execution} (SEC-016/017, CON-003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}) et l'existence des activités via {@link
 * WorkItemService} (module {@code wbs}), jamais par accès direct aux repositories de ces modules
 * (ARC-012). Toute activité d'un autre projet est traitée comme <strong>introuvable</strong> (404,
 * anti-IDOR).
 *
 * <p><strong>OQ-001</strong> : défaut retenu « tout acteur ayant accès au projet », derrière le
 * contrat {@link ProjectService} — remplaçable par une décision du Security Service.
 */
@Component
public class ExecutionAuthorization {

  private final ProjectService projectService;
  private final WorkItemService workItemService;
  private final CurrentActor currentActor;

  public ExecutionAuthorization(
      ProjectService projectService, WorkItemService workItemService, CurrentActor currentActor) {
    this.projectService = projectService;
    this.workItemService = workItemService;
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

  /**
   * Vérifie qu'une activité existe et appartient au projet (contrat {@code wbs}) et la restitue.
   * Lève 404 sinon (cloisonnement projet assuré par le module {@code wbs}).
   */
  public WorkItemResponse requireWorkItem(UUID projectId, UUID workItemId) {
    return workItemService.get(projectId, workItemId);
  }

  /**
   * Récupère l'ensemble des activités du projet via le contrat {@link WorkItemService} (pagination
   * drainée jusqu'à la dernière page). Utilisé pour les écarts et le calcul de progression.
   */
  public List<WorkItemResponse> allWorkItems(UUID projectId) {
    List<WorkItemResponse> all = new ArrayList<>();
    int page = 0;
    while (true) {
      PageResponse<WorkItemResponse> chunk =
          workItemService.list(projectId, page, PagingSupport.MAX_PAGE_SIZE, null);
      all.addAll(chunk.content());
      if (chunk.last() || chunk.content().isEmpty()) {
        break;
      }
      page++;
    }
    return all;
  }
}
