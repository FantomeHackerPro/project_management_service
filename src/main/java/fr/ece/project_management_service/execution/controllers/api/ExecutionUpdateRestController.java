package fr.ece.project_management_service.execution.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.execution.dtos.request.ExecutionUpdateCreateRequest;
import fr.ece.project_management_service.execution.dtos.response.ExecutionUpdateResponse;
import fr.ece.project_management_service.execution.services.ExecutionUpdateService;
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

/** API REST du suivi d'exécution — PMS-EXEC-001/002/004. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/execution-updates",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ExecutionUpdateRestController {

  private final ExecutionUpdateService executionUpdateService;

  public ExecutionUpdateRestController(ExecutionUpdateService executionUpdateService) {
    this.executionUpdateService = executionUpdateService;
  }

  @GetMapping
  public PageResponse<ExecutionUpdateResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) UUID workItemId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return executionUpdateService.list(projectId, workItemId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ExecutionUpdateResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody ExecutionUpdateCreateRequest request) {
    return executionUpdateService.create(projectId, request);
  }
}
