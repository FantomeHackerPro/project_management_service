package fr.ece.project_management_service.wbs.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.wbs.entities.Milestone;
import fr.ece.project_management_service.wbs.entities.WorkItem;
import fr.ece.project_management_service.wbs.repository.MilestoneRepository;
import fr.ece.project_management_service.wbs.repository.WorkItemRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code wbs} (SEC-016/017, CON-003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}), jamais par accès aux repositories du module {@code
 * projet} (ARC-012). L'existence d'un élément WBS ou jalon est cloisonnée au projet : un
 * identifiant d'un autre projet est traité comme <strong>introuvable</strong> (404) afin de ne rien
 * révéler (anti-IDOR).
 *
 * <p>Depuis le câblage de la chaîne d'autorisation (KC-PM-005/007), les opérations protégées
 * commencent par {@link #requireAuthorized} qui vérifie le statut du compte ASPEN (Identity) puis
 * la décision du Security Service ({@code AuthorizationService}). L'accès projet décrit ci-dessus
 * ({@link #requireProjectAccess}) est le <strong>troisième maillon</strong>, appliqué ensuite.
 *
 * <p><strong>OQ-001</strong> : la matrice exacte des droits sur le WBS est un point ouvert. Le
 * défaut retenu est « tout acteur ayant accès au projet (créateur ou membre actif) », derrière le
 * contrat {@link ProjectService} — remplaçable par une décision du Security Service.
 */
@Component
public class WorkItemAuthorization {

  private final ProjectService projectService;
  private final CurrentActor currentActor;
  private final WorkItemRepository workItemRepository;
  private final MilestoneRepository milestoneRepository;
  private final AuthorizationService authorizationService;

  public WorkItemAuthorization(
      ProjectService projectService,
      CurrentActor currentActor,
      WorkItemRepository workItemRepository,
      MilestoneRepository milestoneRepository,
      AuthorizationService authorizationService) {
    this.projectService = projectService;
    this.currentActor = currentActor;
    this.workItemRepository = workItemRepository;
    this.milestoneRepository = milestoneRepository;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code wbs}.
   *
   * <p>Le maillon 3 (accès projet) est porté par {@link #requireProjectAccess}, appliqué
   * <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code wbs.item.create})
   * @param resourceType type de ressource visée (par ex. {@code WBS_ITEM})
   * @param resourceId identifiant de la ressource visée (peut être {@code null})
   * @param projectId contexte projet
   */
  public void requireAuthorized(
      String action, String resourceType, String resourceId, UUID projectId) {
    authorizationService.requirePermission(
        action, resourceType, resourceId, null, projectId, Map.of());
  }

  /**
   * Exige que l'acteur ait accès au projet (créateur ou membre actif) — sinon 403 (fail closed).
   */
  public void requireProjectAccess(UUID projectId) {
    if (!projectService.isAccessible(projectId, actorId())) {
      throw new AccessDeniedException("Accès refusé à ce projet.");
    }
  }

  /** Charge un élément WBS non supprimé du projet donné, ou lève 404 (cloisonnement projet). */
  public WorkItem requireWorkItem(UUID projectId, UUID workItemId) {
    return workItemRepository
        .findByIdAndDeletedAtIsNull(workItemId)
        .filter(item -> item.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Élément WBS introuvable."));
  }

  /** Charge un jalon non supprimé du projet donné, ou lève 404 (cloisonnement projet). */
  public Milestone requireMilestone(UUID projectId, UUID milestoneId) {
    return milestoneRepository
        .findByIdAndDeletedAtIsNull(milestoneId)
        .filter(milestone -> milestone.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Jalon introuvable."));
  }
}
