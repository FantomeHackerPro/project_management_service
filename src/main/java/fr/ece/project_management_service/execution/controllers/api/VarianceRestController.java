package fr.ece.project_management_service.execution.controllers.api;

import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import fr.ece.project_management_service.execution.services.VarianceService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API REST des écarts planification/exécution — PMS-EXEC-005. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/variances",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class VarianceRestController {

  private final VarianceService varianceService;

  public VarianceRestController(VarianceService varianceService) {
    this.varianceService = varianceService;
  }

  @GetMapping
  public List<VarianceResponse> variances(@PathVariable UUID projectId) {
    return varianceService.variances(projectId);
  }
}
