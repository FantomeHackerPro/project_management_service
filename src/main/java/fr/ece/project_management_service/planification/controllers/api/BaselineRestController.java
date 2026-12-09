package fr.ece.project_management_service.planification.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.BaselineCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import fr.ece.project_management_service.planification.services.BaselineService;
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

/** API REST des baselines de planification — PMS-PLAN-010. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/baselines",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class BaselineRestController {

  private final BaselineService baselineService;

  public BaselineRestController(BaselineService baselineService) {
    this.baselineService = baselineService;
  }

  @GetMapping
  public PageResponse<BaselineResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return baselineService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public BaselineResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody BaselineCreateRequest request) {
    return baselineService.create(projectId, request);
  }

  @GetMapping("/{baselineId}")
  public BaselineResponse get(@PathVariable UUID projectId, @PathVariable UUID baselineId) {
    return baselineService.get(projectId, baselineId);
  }

  @PostMapping(path = "/{baselineId}/approve", consumes = MediaType.APPLICATION_JSON_VALUE)
  public BaselineResponse approve(@PathVariable UUID projectId, @PathVariable UUID baselineId) {
    return baselineService.approve(projectId, baselineId);
  }
}
