package fr.ece.project_management_service.planification.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.planification.dtos.request.CalendarCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarExceptionCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.CalendarExceptionResponse;
import fr.ece.project_management_service.planification.dtos.response.CalendarResponse;
import fr.ece.project_management_service.planification.entities.Calendar;
import fr.ece.project_management_service.planification.entities.CalendarException;
import fr.ece.project_management_service.planification.mapper.CalendarExceptionMapper;
import fr.ece.project_management_service.planification.mapper.CalendarMapper;
import fr.ece.project_management_service.planification.repository.CalendarExceptionRepository;
import fr.ece.project_management_service.planification.repository.CalendarRepository;
import fr.ece.project_management_service.planification.services.CalendarService;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link CalendarService} (PMS-PLAN-004/005).
 *
 * <p>Supporte les trois catégories de calendriers (projet, équipe, ressource) et les exceptions de
 * période associées.
 */
@Service
@Transactional
public class CalendarServiceProvider implements CalendarService {

  private static final Set<String> CALENDAR_SORTABLE =
      Set.of("scope", "timezone", "createdAt", "updatedAt");
  private static final Set<String> EXCEPTION_SORTABLE =
      Set.of("periodStart", "type", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "PLANNING_CALENDAR";
  private static final String EXCEPTION_RESOURCE_TYPE = "PLANNING_CALENDAR_EXCEPTION";
  private static final String ACTION = "planning.calendar.manage";

  private final CalendarRepository calendarRepository;
  private final CalendarExceptionRepository calendarExceptionRepository;
  private final PlanificationAuthorization authorization;
  private final CalendarMapper calendarMapper;
  private final CalendarExceptionMapper exceptionMapper;
  private final AuditEventPublisher auditPublisher;

  public CalendarServiceProvider(
      CalendarRepository calendarRepository,
      CalendarExceptionRepository calendarExceptionRepository,
      PlanificationAuthorization authorization,
      CalendarMapper calendarMapper,
      CalendarExceptionMapper exceptionMapper,
      AuditEventPublisher auditPublisher) {
    this.calendarRepository = calendarRepository;
    this.calendarExceptionRepository = calendarExceptionRepository;
    this.authorization = authorization;
    this.calendarMapper = calendarMapper;
    this.exceptionMapper = exceptionMapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public CalendarResponse create(UUID projectId, CalendarCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Calendar calendar = new Calendar();
    calendar.setProjectId(projectId);
    calendar.setScope(request.scope());
    calendar.setScopeRefId(request.scopeRefId());
    calendar.setTimezone(request.timezone());
    calendar.setWorkingRules(request.workingRules());
    calendar.setCreatedBy(actor);
    calendar.setUpdatedBy(actor);
    Calendar saved = calendarRepository.save(calendar);
    publish(actor, AuditAction.CREATE, saved, Map.of("scope", saved.getScope().name()));
    return calendarMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public CalendarResponse get(UUID projectId, UUID calendarId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, calendarId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return calendarMapper.toResponse(authorization.requireCalendar(projectId, calendarId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<CalendarResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, CALENDAR_SORTABLE);
    Page<Calendar> result =
        calendarRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, calendarMapper::toResponse);
  }

  @Override
  public CalendarResponse update(UUID projectId, UUID calendarId, CalendarUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, calendarId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Calendar calendar = authorization.requireCalendar(projectId, calendarId);
    calendar.setScopeRefId(request.scopeRefId());
    calendar.setTimezone(request.timezone());
    calendar.setWorkingRules(request.workingRules());
    calendar.setUpdatedBy(actor);
    Calendar saved = calendarRepository.save(calendar);
    publish(actor, AuditAction.UPDATE, saved, Map.of("scope", saved.getScope().name()));
    return calendarMapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID calendarId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, calendarId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Calendar calendar = authorization.requireCalendar(projectId, calendarId);
    calendar.setDeletedAt(Instant.now());
    calendar.setUpdatedBy(actor);
    Calendar saved = calendarRepository.save(calendar);
    publish(actor, AuditAction.DELETE, saved, Map.of("scope", saved.getScope().name()));
  }

  @Override
  public CalendarExceptionResponse createException(
      UUID projectId, UUID calendarId, CalendarExceptionCreateRequest request) {
    authorization.requireAuthorized(ACTION, EXCEPTION_RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireCalendar(projectId, calendarId);
    if (request.periodEnd().isBefore(request.periodStart())) {
      throw new BusinessRuleViolationException(
          "La fin de la période doit être postérieure ou égale au début.");
    }
    CalendarException exception = new CalendarException();
    exception.setCalendarId(calendarId);
    exception.setPeriodStart(request.periodStart());
    exception.setPeriodEnd(request.periodEnd());
    exception.setType(request.type());
    exception.setCreatedBy(actor);
    exception.setUpdatedBy(actor);
    CalendarException saved = calendarExceptionRepository.save(exception);
    auditPublisher.publish(
        new AuditEvent(
            actor,
            AuditAction.CREATE,
            "CALENDAR_EXCEPTION",
            saved.getId() == null ? null : saved.getId().toString(),
            null,
            projectId,
            Map.of("type", saved.getType())));
    return exceptionMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<CalendarExceptionResponse> listExceptions(
      UUID projectId, UUID calendarId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, EXCEPTION_RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    authorization.requireCalendar(projectId, calendarId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, EXCEPTION_SORTABLE);
    Page<CalendarException> result =
        calendarExceptionRepository.findByCalendarIdAndDeletedAtIsNull(calendarId, pageable);
    return PageResponse.from(result, exceptionMapper::toResponse);
  }

  @Override
  public void deleteException(UUID projectId, UUID calendarId, UUID exceptionId) {
    authorization.requireAuthorized(
        ACTION, EXCEPTION_RESOURCE_TYPE, exceptionId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireCalendar(projectId, calendarId);
    CalendarException exception = authorization.requireCalendarException(calendarId, exceptionId);
    exception.setDeletedAt(Instant.now());
    exception.setUpdatedBy(actor);
    CalendarException saved = calendarExceptionRepository.save(exception);
    auditPublisher.publish(
        new AuditEvent(
            actor,
            AuditAction.DELETE,
            "CALENDAR_EXCEPTION",
            saved.getId() == null ? null : saved.getId().toString(),
            null,
            projectId,
            Map.of("type", saved.getType())));
  }

  private void publish(
      String actor, AuditAction action, Calendar calendar, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "CALENDAR",
            calendar.getId() == null ? null : calendar.getId().toString(),
            null,
            calendar.getProjectId(),
            summary));
  }
}
