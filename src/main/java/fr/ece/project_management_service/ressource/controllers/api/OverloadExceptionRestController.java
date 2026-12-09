package fr.ece.project_management_service.ressource.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.OverloadExceptionCreateRequest;
import fr.ece.project_management_service.ressource.dtos.response.OverloadExceptionResponse;
import fr.ece.project_management_service.ressource.services.OverloadExceptionService;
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

/** API REST des exceptions de surcharge confirmées — PMS-RES-006. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/overload-exceptions",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class OverloadExceptionRestController {

  private final OverloadExceptionService overloadExceptionService;

  public OverloadExceptionRestController(OverloadExceptionService overloadExceptionService) {
    this.overloadExceptionService = overloadExceptionService;
  }

  @GetMapping
  public PageResponse<OverloadExceptionResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return overloadExceptionService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public OverloadExceptionResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody OverloadExceptionCreateRequest request) {
    return overloadExceptionService.create(projectId, request);
  }

  @GetMapping("/{exceptionId}")
  public OverloadExceptionResponse get(
      @PathVariable UUID projectId, @PathVariable UUID exceptionId) {
    return overloadExceptionService.get(projectId, exceptionId);
  }
}
