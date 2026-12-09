package fr.ece.project_management_service.ressource.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.ResourceCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import fr.ece.project_management_service.ressource.services.ResourceService;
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

/** API REST des ressources de projet — PMS-RES-001. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/resources",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ResourceRestController {

  private final ResourceService resourceService;

  public ResourceRestController(ResourceService resourceService) {
    this.resourceService = resourceService;
  }

  @GetMapping
  public PageResponse<ResourceResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return resourceService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ResourceResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody ResourceCreateRequest request) {
    return resourceService.create(projectId, request);
  }

  @GetMapping("/{resourceId}")
  public ResourceResponse get(@PathVariable UUID projectId, @PathVariable UUID resourceId) {
    return resourceService.get(projectId, resourceId);
  }

  @PutMapping(path = "/{resourceId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResourceResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @Valid @RequestBody ResourceUpdateRequest request) {
    return resourceService.update(projectId, resourceId, request);
  }

  @DeleteMapping("/{resourceId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID resourceId) {
    resourceService.delete(projectId, resourceId);
  }
}
