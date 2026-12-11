package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.planification.entities.Baseline;
import fr.ece.project_management_service.planification.entities.Calendar;
import fr.ece.project_management_service.planification.entities.CalendarException;
import fr.ece.project_management_service.planification.entities.Constraint;
import fr.ece.project_management_service.planification.entities.Dependency;
import fr.ece.project_management_service.planification.repository.BaselineRepository;
import fr.ece.project_management_service.planification.repository.CalendarExceptionRepository;
import fr.ece.project_management_service.planification.repository.CalendarRepository;
import fr.ece.project_management_service.planification.repository.ConstraintRepository;
import fr.ece.project_management_service.planification.repository.DependencyRepository;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code planification} (SEC-016/017, CON-003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}) et l'existence des activités via {@link
 * WorkItemService} (interface du module {@code wbs}), jamais par accès direct aux repositories de
 * ces modules (ARC-012). Toute ressource d'un autre projet est traitée comme
 * <strong>introuvable</strong> (404, anti-IDOR).
 *
 * <p>Depuis le câblage de la chaîne d'autorisation (KC-PM-005/007), les opérations protégées
 * commencent par {@link #requireAuthorized} qui vérifie le statut du compte ASPEN (Identity) puis
 * la décision du Security Service ({@code AuthorizationService}). L'accès projet décrit ci-dessus
 * ({@link #requireProjectAccess}) est le <strong>troisième maillon</strong>, appliqué ensuite.
 *
 * <p><strong>OQ-001</strong> : le défaut retenu est « tout acteur ayant accès au projet », derrière
 * le contrat {@link ProjectService} — remplaçable par une décision du Security Service.
 */
@Component
public class PlanificationAuthorization {

  private final ProjectService projectService;
  private final WorkItemService workItemService;
  private final CurrentActor currentActor;
  private final DependencyRepository dependencyRepository;
  private final CalendarRepository calendarRepository;
  private final CalendarExceptionRepository calendarExceptionRepository;
  private final ConstraintRepository constraintRepository;
  private final BaselineRepository baselineRepository;
  private final AuthorizationService authorizationService;

  public PlanificationAuthorization(
      ProjectService projectService,
      WorkItemService workItemService,
      CurrentActor currentActor,
      DependencyRepository dependencyRepository,
      CalendarRepository calendarRepository,
      CalendarExceptionRepository calendarExceptionRepository,
      ConstraintRepository constraintRepository,
      BaselineRepository baselineRepository,
      AuthorizationService authorizationService) {
    this.projectService = projectService;
    this.workItemService = workItemService;
    this.currentActor = currentActor;
    this.dependencyRepository = dependencyRepository;
    this.calendarRepository = calendarRepository;
    this.calendarExceptionRepository = calendarExceptionRepository;
    this.constraintRepository = constraintRepository;
    this.baselineRepository = baselineRepository;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code planification}.
   *
   * <p>Le maillon 3 (accès projet) est porté par {@link #requireProjectAccess}, appliqué
   * <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code planning.dependency.manage})
   * @param resourceType type de ressource visée (par ex. {@code PLANNING_DEPENDENCY})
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
   * Vérifie qu'un élément WBS existe et appartient au projet (contrat {@code wbs}). Lève 404 sinon
   * (cloisonnement projet assuré par le module {@code wbs}).
   */
  public void requireWorkItem(UUID projectId, UUID workItemId) {
    workItemService.get(projectId, workItemId);
  }

  /**
   * Récupère l'ensemble des éléments WBS d'un projet via le contrat {@link WorkItemService}
   * (pagination drainée jusqu'à la dernière page). Utilisé pour figer une baseline et recalculer la
   * planification.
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

  public Dependency requireDependency(UUID projectId, UUID dependencyId) {
    return dependencyRepository
        .findByIdAndDeletedAtIsNull(dependencyId)
        .filter(dependency -> dependency.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Dépendance introuvable."));
  }

  public Calendar requireCalendar(UUID projectId, UUID calendarId) {
    return calendarRepository
        .findByIdAndDeletedAtIsNull(calendarId)
        .filter(calendar -> calendar.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Calendrier introuvable."));
  }

  public CalendarException requireCalendarException(UUID calendarId, UUID exceptionId) {
    return calendarExceptionRepository
        .findByIdAndDeletedAtIsNull(exceptionId)
        .filter(exception -> exception.getCalendarId().equals(calendarId))
        .orElseThrow(() -> new ResourceNotFoundException("Exception de calendrier introuvable."));
  }

  public Constraint requireConstraint(UUID projectId, UUID constraintId) {
    return constraintRepository
        .findByIdAndDeletedAtIsNull(constraintId)
        .filter(constraint -> constraint.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Contrainte introuvable."));
  }

  public Baseline requireBaseline(UUID projectId, UUID baselineId) {
    return baselineRepository
        .findByIdAndDeletedAtIsNull(baselineId)
        .filter(baseline -> baseline.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Baseline introuvable."));
  }
}
