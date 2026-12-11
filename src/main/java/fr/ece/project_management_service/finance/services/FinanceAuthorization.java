package fr.ece.project_management_service.finance.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.finance.entities.Budget;
import fr.ece.project_management_service.finance.entities.CostRecord;
import fr.ece.project_management_service.finance.repository.BudgetRepository;
import fr.ece.project_management_service.finance.repository.CostRecordRepository;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.ressource.services.ResourceService;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code finance} (SEC-016/017, CON-003).
 *
 * <p>Le périmètre projet est vérifié <strong>exclusivement</strong> via le contrat inter-modules
 * {@link ProjectService} ({@code isAccessible}), l'existence des activités via {@link
 * WorkItemService} (module {@code wbs}) et celle des ressources via {@link ResourceService} (module
 * {@code ressource}), jamais par accès direct aux repositories de ces modules (ARC-012). Tout
 * budget ou coût d'un autre projet est traité comme <strong>introuvable</strong> (404, anti-IDOR).
 */
@Component
public class FinanceAuthorization {

  private final ProjectService projectService;
  private final WorkItemService workItemService;
  private final ResourceService resourceService;
  private final CurrentActor currentActor;
  private final BudgetRepository budgetRepository;
  private final CostRecordRepository costRecordRepository;
  private final AuthorizationService authorizationService;

  public FinanceAuthorization(
      ProjectService projectService,
      WorkItemService workItemService,
      ResourceService resourceService,
      CurrentActor currentActor,
      BudgetRepository budgetRepository,
      CostRecordRepository costRecordRepository,
      AuthorizationService authorizationService) {
    this.projectService = projectService;
    this.workItemService = workItemService;
    this.resourceService = resourceService;
    this.currentActor = currentActor;
    this.budgetRepository = budgetRepository;
    this.costRecordRepository = costRecordRepository;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code finance}.
   *
   * <p>Le maillon 3 (accès projet) est porté par {@link #requireProjectAccess}, appliqué
   * <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code finance.budget.manage})
   * @param resourceType type de ressource visée (par ex. {@code FINANCE_BUDGET})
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

  public Budget requireBudget(UUID projectId, UUID budgetId) {
    return budgetRepository
        .findByIdAndDeletedAtIsNull(budgetId)
        .filter(budget -> budget.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Budget introuvable."));
  }

  public CostRecord requireCostRecord(UUID projectId, UUID costId) {
    return costRecordRepository
        .findByIdAndDeletedAtIsNull(costId)
        .filter(cost -> cost.getProjectId().equals(projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Coût introuvable."));
  }

  /**
   * Vérifie qu'une activité existe et appartient au projet (contrat {@code wbs}) si un identifiant
   * est fourni. Lève 404 sinon (cloisonnement projet assuré par le module {@code wbs}).
   */
  public void requireWorkItem(UUID projectId, UUID workItemId) {
    if (workItemId != null) {
      workItemService.get(projectId, workItemId);
    }
  }

  /**
   * Vérifie qu'une ressource existe et appartient au projet (contrat {@code ressource}) si un
   * identifiant est fourni. Lève 404 sinon.
   */
  public void requireResource(UUID projectId, UUID resourceId) {
    if (resourceId != null) {
      resourceService.get(projectId, resourceId);
    }
  }
}
