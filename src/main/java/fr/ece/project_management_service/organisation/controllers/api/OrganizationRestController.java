package fr.ece.project_management_service.organisation.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationCreateRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationResponse;
import fr.ece.project_management_service.organisation.services.OrganizationService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API REST des organisations (PMS-ORG-001/002). Aucune entité JPA n'est exposée (BP-003). */
@RestController
@RequestMapping(path = "/api/v1/organizations", produces = MediaType.APPLICATION_JSON_VALUE)
public class OrganizationRestController {

  private final OrganizationService organizationService;

  public OrganizationRestController(OrganizationService organizationService) {
    this.organizationService = organizationService;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public OrganizationResponse create(@Valid @RequestBody OrganizationCreateRequest request) {
    return organizationService.create(request);
  }

  @GetMapping
  public PageResponse<OrganizationResponse> list(
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return organizationService.listVisible(page, size, sort);
  }

  @GetMapping("/{organizationId}")
  public OrganizationResponse get(@PathVariable UUID organizationId) {
    return organizationService.get(organizationId);
  }

  @PutMapping(path = "/{organizationId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public OrganizationResponse update(
      @PathVariable UUID organizationId, @Valid @RequestBody OrganizationUpdateRequest request) {
    return organizationService.update(organizationId, request);
  }
}
