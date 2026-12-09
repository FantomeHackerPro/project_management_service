package fr.ece.project_management_service.projet.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.projet.dtos.request.ProjectCreateRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectResponse;
import fr.ece.project_management_service.projet.services.ProjectService;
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

/** API REST des projets (PMS-PRJ-001..005). Aucune entité JPA n'est exposée (BP-003). */
@RestController
@RequestMapping(path = "/api/v1/projects", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProjectRestController {

  private final ProjectService projectService;

  public ProjectRestController(ProjectService projectService) {
    this.projectService = projectService;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ProjectResponse create(@Valid @RequestBody ProjectCreateRequest request) {
    return projectService.create(request);
  }

  @GetMapping
  public PageResponse<ProjectResponse> list(
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return projectService.listVisible(page, size, sort);
  }

  @GetMapping("/{projectId}")
  public ProjectResponse get(@PathVariable UUID projectId) {
    return projectService.get(projectId);
  }

  @PutMapping(path = "/{projectId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ProjectResponse update(
      @PathVariable UUID projectId, @Valid @RequestBody ProjectUpdateRequest request) {
    return projectService.update(projectId, request);
  }

  @PostMapping("/{projectId}/archive")
  public ProjectResponse archive(@PathVariable UUID projectId) {
    return projectService.archive(projectId);
  }

  @PostMapping("/{projectId}/restore")
  public ProjectResponse restore(@PathVariable UUID projectId) {
    return projectService.restore(projectId);
  }

  @DeleteMapping("/{projectId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId) {
    projectService.delete(projectId);
  }
}
