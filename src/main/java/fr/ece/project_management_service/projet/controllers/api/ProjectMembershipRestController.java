package fr.ece.project_management_service.projet.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.projet.dtos.request.ProjectMemberAddRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectMembershipUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectMembershipResponse;
import fr.ece.project_management_service.projet.services.ProjectMembershipService;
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

/** API REST des adhésions projet (PMS-PRJ-006). */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/members",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ProjectMembershipRestController {

  private final ProjectMembershipService membershipService;

  public ProjectMembershipRestController(ProjectMembershipService membershipService) {
    this.membershipService = membershipService;
  }

  @GetMapping
  public PageResponse<ProjectMembershipResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return membershipService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ProjectMembershipResponse add(
      @PathVariable UUID projectId, @Valid @RequestBody ProjectMemberAddRequest request) {
    return membershipService.add(projectId, request);
  }

  @PutMapping(path = "/{membershipId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ProjectMembershipResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID membershipId,
      @Valid @RequestBody ProjectMembershipUpdateRequest request) {
    return membershipService.update(projectId, membershipId, request);
  }

  @DeleteMapping("/{membershipId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remove(@PathVariable UUID projectId, @PathVariable UUID membershipId) {
    membershipService.remove(projectId, membershipId);
  }
}
