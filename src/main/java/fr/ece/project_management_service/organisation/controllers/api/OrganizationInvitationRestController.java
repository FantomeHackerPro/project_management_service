package fr.ece.project_management_service.organisation.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationInvitationRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import fr.ece.project_management_service.organisation.services.OrganizationInvitationService;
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

/** API REST des invitations d'organisation (PMS-ORG-003/004). */
@RestController
@RequestMapping(
    path = "/api/v1/organizations/{organizationId}/invitations",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class OrganizationInvitationRestController {

  private final OrganizationInvitationService invitationService;

  public OrganizationInvitationRestController(OrganizationInvitationService invitationService) {
    this.invitationService = invitationService;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public OrganizationInvitationResponse invite(
      @PathVariable UUID organizationId,
      @Valid @RequestBody OrganizationInvitationRequest request) {
    return invitationService.invite(organizationId, request);
  }

  @GetMapping
  public PageResponse<OrganizationInvitationResponse> list(
      @PathVariable UUID organizationId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return invitationService.list(organizationId, page, size, sort);
  }

  @PostMapping("/{invitationId}/accept")
  public OrganizationInvitationResponse accept(
      @PathVariable UUID organizationId, @PathVariable UUID invitationId) {
    return invitationService.accept(organizationId, invitationId);
  }

  @PostMapping("/{invitationId}/decline")
  public OrganizationInvitationResponse decline(
      @PathVariable UUID organizationId, @PathVariable UUID invitationId) {
    return invitationService.decline(organizationId, invitationId);
  }
}
