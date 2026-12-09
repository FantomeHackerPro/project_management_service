package fr.ece.project_management_service.ressource.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceAssignmentResponse;
import fr.ece.project_management_service.ressource.services.ResourceAssignmentService;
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

/** API REST des affectations ressource ↔ activité — PMS-RES-002. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/resources/{resourceId}/assignments",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ResourceAssignmentRestController {

  private final ResourceAssignmentService assignmentService;

  public ResourceAssignmentRestController(ResourceAssignmentService assignmentService) {
    this.assignmentService = assignmentService;
  }

  @GetMapping
  public PageResponse<ResourceAssignmentResponse> list(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return assignmentService.list(projectId, resourceId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ResourceAssignmentResponse create(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @Valid @RequestBody ResourceAssignmentCreateRequest request) {
    return assignmentService.create(projectId, resourceId, request);
  }

  @GetMapping("/{assignmentId}")
  public ResourceAssignmentResponse get(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @PathVariable UUID assignmentId) {
    return assignmentService.get(projectId, resourceId, assignmentId);
  }

  @PutMapping(path = "/{assignmentId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResourceAssignmentResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @PathVariable UUID assignmentId,
      @Valid @RequestBody ResourceAssignmentUpdateRequest request) {
    return assignmentService.update(projectId, resourceId, assignmentId, request);
  }

  @DeleteMapping("/{assignmentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(
      @PathVariable UUID projectId,
      @PathVariable UUID resourceId,
      @PathVariable UUID assignmentId) {
    assignmentService.delete(projectId, resourceId, assignmentId);
  }
}
