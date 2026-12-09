package fr.ece.project_management_service.organisation.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMemberAddRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMembershipUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationMembershipResponse;
import fr.ece.project_management_service.organisation.services.OrganizationMembershipService;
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

/** API REST des adhésions d'organisation (PMS-ORG-005). */
@RestController
@RequestMapping(
    path = "/api/v1/organizations/{organizationId}/members",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class OrganizationMembershipRestController {

  private final OrganizationMembershipService membershipService;

  public OrganizationMembershipRestController(OrganizationMembershipService membershipService) {
    this.membershipService = membershipService;
  }

  @GetMapping
  public PageResponse<OrganizationMembershipResponse> list(
      @PathVariable UUID organizationId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return membershipService.list(organizationId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public OrganizationMembershipResponse add(
      @PathVariable UUID organizationId, @Valid @RequestBody OrganizationMemberAddRequest request) {
    return membershipService.add(organizationId, request);
  }

  @PutMapping(path = "/{membershipId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public OrganizationMembershipResponse updateStatus(
      @PathVariable UUID organizationId,
      @PathVariable UUID membershipId,
      @Valid @RequestBody OrganizationMembershipUpdateRequest request) {
    return membershipService.updateStatus(organizationId, membershipId, request);
  }

  @DeleteMapping("/{membershipId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remove(@PathVariable UUID organizationId, @PathVariable UUID membershipId) {
    membershipService.remove(organizationId, membershipId);
  }
}
