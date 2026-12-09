package fr.ece.project_management_service.finance.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.finance.dtos.request.CostRecordCreateRequest;
import fr.ece.project_management_service.finance.dtos.response.CostRecordResponse;
import fr.ece.project_management_service.finance.services.CostService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API REST des coûts planifiés/réalisés d'un projet — PMS-FIN-002/003. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/costs",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class CostRecordRestController {

  private final CostService costService;

  public CostRecordRestController(CostService costService) {
    this.costService = costService;
  }

  @GetMapping
  public PageResponse<CostRecordResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return costService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public CostRecordResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody CostRecordCreateRequest request) {
    return costService.create(projectId, request);
  }

  @GetMapping("/{costId}")
  public CostRecordResponse get(@PathVariable UUID projectId, @PathVariable UUID costId) {
    return costService.get(projectId, costId);
  }
}
