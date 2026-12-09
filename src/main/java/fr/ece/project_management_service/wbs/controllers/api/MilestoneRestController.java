package fr.ece.project_management_service.wbs.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.MilestoneResponse;
import fr.ece.project_management_service.wbs.services.MilestoneService;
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

/** API REST des jalons d'un projet (PMS-WBS-003). */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/milestones",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class MilestoneRestController {

  private final MilestoneService milestoneService;

  public MilestoneRestController(MilestoneService milestoneService) {
    this.milestoneService = milestoneService;
  }

  @GetMapping
  public PageResponse<MilestoneResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return milestoneService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public MilestoneResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody MilestoneCreateRequest request) {
    return milestoneService.create(projectId, request);
  }

  @GetMapping("/{milestoneId}")
  public MilestoneResponse get(@PathVariable UUID projectId, @PathVariable UUID milestoneId) {
    return milestoneService.get(projectId, milestoneId);
  }

  @PutMapping(path = "/{milestoneId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public MilestoneResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID milestoneId,
      @Valid @RequestBody MilestoneUpdateRequest request) {
    return milestoneService.update(projectId, milestoneId, request);
  }

  @DeleteMapping("/{milestoneId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID milestoneId) {
    milestoneService.delete(projectId, milestoneId);
  }
}
