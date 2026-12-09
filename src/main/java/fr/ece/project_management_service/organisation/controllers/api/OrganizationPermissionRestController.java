package fr.ece.project_management_service.organisation.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationPermissionGrantRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationPermissionResponse;
import fr.ece.project_management_service.organisation.services.OrganizationPermissionService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API REST des permissions Admin explicites (Owner-only — PMS-ORG-006). */
@RestController
@RequestMapping(
    path = "/api/v1/organizations/{organizationId}/permissions",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class OrganizationPermissionRestController {

  private final OrganizationPermissionService permissionService;

  public OrganizationPermissionRestController(OrganizationPermissionService permissionService) {
    this.permissionService = permissionService;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public OrganizationPermissionResponse grant(
      @PathVariable UUID organizationId,
      @Valid @RequestBody OrganizationPermissionGrantRequest request) {
    return permissionService.grant(organizationId, request);
  }

  @GetMapping
  public PageResponse<OrganizationPermissionResponse> list(
      @PathVariable UUID organizationId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return permissionService.list(organizationId, page, size, sort);
  }

  @DeleteMapping("/{grantId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revoke(@PathVariable UUID organizationId, @PathVariable UUID grantId) {
    permissionService.revoke(organizationId, grantId);
  }
}
