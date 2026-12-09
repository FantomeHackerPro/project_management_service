package fr.ece.project_management_service.planification.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.DependencyCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.DependencyUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.DependencyResponse;
import fr.ece.project_management_service.planification.services.DependencyService;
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

/** API REST des dépendances entre activités — PMS-PLAN-002/003. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/dependencies",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class DependencyRestController {

  private final DependencyService dependencyService;

  public DependencyRestController(DependencyService dependencyService) {
    this.dependencyService = dependencyService;
  }

  @GetMapping
  public PageResponse<DependencyResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return dependencyService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public DependencyResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody DependencyCreateRequest request) {
    return dependencyService.create(projectId, request);
  }

  @GetMapping("/{dependencyId}")
  public DependencyResponse get(@PathVariable UUID projectId, @PathVariable UUID dependencyId) {
    return dependencyService.get(projectId, dependencyId);
  }

  @PutMapping(path = "/{dependencyId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public DependencyResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID dependencyId,
      @Valid @RequestBody DependencyUpdateRequest request) {
    return dependencyService.update(projectId, dependencyId, request);
  }

  @DeleteMapping("/{dependencyId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID dependencyId) {
    dependencyService.delete(projectId, dependencyId);
  }
}
