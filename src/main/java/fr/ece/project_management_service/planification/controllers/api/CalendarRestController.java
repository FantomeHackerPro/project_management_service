package fr.ece.project_management_service.planification.controllers.api;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.CalendarCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarExceptionCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.CalendarExceptionResponse;
import fr.ece.project_management_service.planification.dtos.response.CalendarResponse;
import fr.ece.project_management_service.planification.services.CalendarService;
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

/** API REST des calendriers et de leurs exceptions — PMS-PLAN-004/005. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/calendars",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class CalendarRestController {

  private final CalendarService calendarService;

  public CalendarRestController(CalendarService calendarService) {
    this.calendarService = calendarService;
  }

  @GetMapping
  public PageResponse<CalendarResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return calendarService.list(projectId, page, size, sort);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public CalendarResponse create(
      @PathVariable UUID projectId, @Valid @RequestBody CalendarCreateRequest request) {
    return calendarService.create(projectId, request);
  }

  @GetMapping("/{calendarId}")
  public CalendarResponse get(@PathVariable UUID projectId, @PathVariable UUID calendarId) {
    return calendarService.get(projectId, calendarId);
  }

  @PutMapping(path = "/{calendarId}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public CalendarResponse update(
      @PathVariable UUID projectId,
      @PathVariable UUID calendarId,
      @Valid @RequestBody CalendarUpdateRequest request) {
    return calendarService.update(projectId, calendarId, request);
  }

  @DeleteMapping("/{calendarId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID projectId, @PathVariable UUID calendarId) {
    calendarService.delete(projectId, calendarId);
  }

  @GetMapping("/{calendarId}/exceptions")
  public PageResponse<CalendarExceptionResponse> listExceptions(
      @PathVariable UUID projectId,
      @PathVariable UUID calendarId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return calendarService.listExceptions(projectId, calendarId, page, size, sort);
  }

  @PostMapping(path = "/{calendarId}/exceptions", consumes = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public CalendarExceptionResponse createException(
      @PathVariable UUID projectId,
      @PathVariable UUID calendarId,
      @Valid @RequestBody CalendarExceptionCreateRequest request) {
    return calendarService.createException(projectId, calendarId, request);
  }

  @DeleteMapping("/{calendarId}/exceptions/{exceptionId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteException(
      @PathVariable UUID projectId, @PathVariable UUID calendarId, @PathVariable UUID exceptionId) {
    calendarService.deleteException(projectId, calendarId, exceptionId);
  }
}
