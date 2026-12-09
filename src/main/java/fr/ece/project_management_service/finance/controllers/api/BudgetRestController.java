package fr.ece.project_management_service.finance.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.finance.dtos.request.BudgetCreateRequest;
import fr.ece.project_management_service.finance.dtos.request.BudgetUpdateRequest;
import fr.ece.project_management_service.finance.dtos.response.BudgetResponse;
import fr.ece.project_management_service.finance.services.BudgetService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API REST des enveloppes budgétaires de projet — PMS-FIN-001. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/budgets",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class BudgetRestController {

  private final BudgetService budgetService;

  public BudgetRestController(BudgetService budgetService) {
    this.budgetService = budgetService;
  }

  @GetMapping
  public PageResponse<BudgetResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return budgetService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public BudgetResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody BudgetCreateRequest request) {
    return budgetService.create(projectId, request);
  }

  @GetMapping("/{budgetId}")
  public BudgetResponse get(@PathVariable UUID projectId, @PathVariable UUID budgetId) {
    return budgetService.get(projectId, budgetId);
  }

  @PutMapping(path = "/{budgetId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public BudgetResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID budgetId,
      @Valid @RequestBody BudgetUpdateRequest request) {
    return budgetService.update(projectId, budgetId, request);
  }

  @DeleteMapping("/{budgetId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID budgetId) {
    budgetService.delete(projectId, budgetId);
  }
}
