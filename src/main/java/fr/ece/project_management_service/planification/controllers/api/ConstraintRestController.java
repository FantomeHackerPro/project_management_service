package fr.ece.project_management_service.planification.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.ConstraintCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.ConstraintUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.ConstraintResponse;
import fr.ece.project_management_service.planification.services.ConstraintService;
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

/** API REST des contraintes de dates — PMS-PLAN-006. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/constraints",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ConstraintRestController {

  private final ConstraintService constraintService;

  public ConstraintRestController(ConstraintService constraintService) {
    this.constraintService = constraintService;
  }

  @GetMapping
  public PageResponse<ConstraintResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return constraintService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ConstraintResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody ConstraintCreateRequest request) {
    return constraintService.create(projectId, request);
  }

  @GetMapping("/{constraintId}")
  public ConstraintResponse get(@PathVariable UUID projectId, @PathVariable UUID constraintId) {
    return constraintService.get(projectId, constraintId);
  }

  @PutMapping(path = "/{constraintId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ConstraintResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID constraintId,
      @Valid @RequestBody ConstraintUpdateRequest request) {
    return constraintService.update(projectId, constraintId, request);
  }

  @DeleteMapping("/{constraintId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID constraintId) {
    constraintService.delete(projectId, constraintId);
  }
}
