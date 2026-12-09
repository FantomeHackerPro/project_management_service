package fr.ece.project_management_service.wbs.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemMoveRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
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

/** API REST de la structure de découpage (WBS) — PMS-WBS-001..005. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/work-items",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class WorkItemRestController {

  private final WorkItemService workItemService;

  public WorkItemRestController(WorkItemService workItemService) {
    this.workItemService = workItemService;
  }

  @GetMapping
  public PageResponse<WorkItemResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return workItemService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public WorkItemResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody WorkItemCreateRequest request) {
    return workItemService.create(projectId, request);
  }

  @GetMapping("/{workItemId}")
  public WorkItemResponse get(@PathVariable UUID projectId, @PathVariable UUID workItemId) {
    return workItemService.get(projectId, workItemId);
  }

  @PutMapping(path = "/{workItemId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public WorkItemResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID workItemId,
      @Valid @RequestBody WorkItemUpdateRequest request) {
    return workItemService.update(projectId, workItemId, request);
  }

  @PostMapping(path = "/{workItemId}/move", consumes = MediaType.APPLICATION_JSON_VALUE)
  public WorkItemResponse move(
      @PathVariable UUID projectId,
      @PathVariable UUID workItemId,
      @Valid @RequestBody WorkItemMoveRequest request) {
    return workItemService.move(projectId, workItemId, request);
  }

  @DeleteMapping("/{workItemId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID workItemId) {
    workItemService.delete(projectId, workItemId);
  }
}
