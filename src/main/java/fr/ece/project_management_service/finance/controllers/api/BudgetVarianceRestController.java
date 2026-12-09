package fr.ece.project_management_service.finance.controllers.api;

import fr.ece.project_management_service.finance.dtos.response.BudgetVarianceResponse;
import fr.ece.project_management_service.finance.services.BudgetVarianceService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de comparaison budget prévu / consommation réelle — PMS-FIN-004.
 *
 * <p>Résultat calculé, en <strong>lecture seule</strong> : aucune donnée n'est modifiée.
 */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/budget-vs-actual",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class BudgetVarianceRestController {

  private final BudgetVarianceService budgetVarianceService;

  public BudgetVarianceRestController(BudgetVarianceService budgetVarianceService) {
    this.budgetVarianceService = budgetVarianceService;
  }

  @GetMapping
  public List<BudgetVarianceResponse> variance(@PathVariable UUID projectId) {
    return budgetVarianceService.computeVariance(projectId);
  }
}
