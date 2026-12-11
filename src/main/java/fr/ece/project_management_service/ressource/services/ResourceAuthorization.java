package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.planification.services.CalendarService;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.ressource.entities.OverloadException;
import fr.ece.project_management_service.ressource.entities.Resource;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import fr.ece.project_management_service.ressource.repository.OverloadExceptionRepository;
import fr.ece.project_management_service.ressource.repository.ResourceAssignmentRepository;
import fr.ece.project_management_service.ressource.repository.ResourceRepository;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code ressource} (SEC-016/017, CON-003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}), l'existence des activités via {@link
 * WorkItemService} (module {@code wbs}) et celle des calendriers via {@link CalendarService}
 * (module {@code planification}), jamais par accès direct aux repositories de ces modules
 * (ARC-012). Toute ressource d'un autre projet est traitée comme <strong>introuvable</strong> (404,
 * anti-IDOR).
 *
 * <p><strong>OQ-001/OQ-007</strong> : le défaut retenu pour l'autorisation d'une exception de
 * surcharge est « tout acteur ayant accès au projet », derrière cette garde — remplaçable par une
 * décision du Security Service.
 */
@Component
public class ResourceAuthorization {

  private final ProjectService projectService;
  private final WorkItemService workItemService;
  private final CalendarService calendarService;
  private final CurrentActor currentActor;
  private final ResourceRepository resourceRepository;
  private final ResourceAssignmentRepository assignmentRepository;
  private final OverloadExceptionRepository overloadExceptionRepository;
  private final AuthorizationService authorizationService;

  public ResourceAuthorization(
      ProjectService projectService,
      WorkItemService workItemService,
      CalendarService calendarService,
      CurrentActor currentActor,
      ResourceRepository resourceRepository,
      ResourceAssignmentRepository assignmentRepository,
      OverloadExceptionRepository overloadExceptionRepository,
      AuthorizationService authorizationService) {
    this.projectService = projectService;
    this.workItemService = workItemService;
    this.calendarService = calendarService;
    this.currentActor = currentActor;
    this.resourceRepository = resourceRepository;
    this.assignmentRepository = assignmentRepository;
    this.overloadExceptionRepository = overloadExceptionRepository;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code ressource}.
   *
   * <p>Le maillon 3 (accès projet) est porté par {@link #requireProjectAccess}, appliqué
   * <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code resource.manage})
   * @param resourceType type de ressource visée (par ex. {@code RESOURCE})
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

  /**
   * Permission requise pour confirmer une exception de surcharge (PMS-RES-006). Défaut remplaçable
   * : tout acteur ayant accès au projet (OQ-001/OQ-007).
   */
  public void requireOverloadPermission(UUID projectId) {
    requireProjectAccess(projectId);
  }

  /**
   * Vérifie qu'un élément WBS existe et appartient au projet (contrat {@code wbs}). Lève 404 sinon
   * (cloisonnement projet assuré par le module {@code wbs}).
   */
  public void requireWorkItem(UUID projectId, UUID workItemId) {
    workItemService.get(projectId, workItemId);
  }

  /**
   * Vérifie qu'un calendrier existe et appartient au projet (contrat {@code planification}) si un
   * identifiant est fourni. Lève 404 sinon.
   */
  public void requireCalendar(UUID projectId, UUID calendarId) {
    if (calendarId != null) {
      calendarService.get(projectId, calendarId);
    }
  }

  public Resource requireResource(UUID projectId, UUID resourceId) {
    return resourceRepository
        .findByIdAndDeletedAtIsNull(resourceId)
        .filter(resource -> resource.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable."));
  }

  public ResourceAssignment requireAssignment(UUID resourceId, UUID assignmentId) {
    return assignmentRepository
        .findByIdAndDeletedAtIsNull(assignmentId)
        .filter(assignment -> assignment.getResourceId().equals(resourceId))
        .orElseThrow(() -> new ResourceNotFoundException("Affectation introuvable."));
  }

  public OverloadException requireOverloadException(UUID projectId, UUID exceptionId) {
    return overloadExceptionRepository
        .findByIdAndDeletedAtIsNull(exceptionId)
        .filter(exception -> exception.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Exception de surcharge introuvable."));
  }
}
