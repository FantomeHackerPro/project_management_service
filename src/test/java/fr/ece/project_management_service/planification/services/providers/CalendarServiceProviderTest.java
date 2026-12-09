package fr.ece.project_management_service.planification.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.CalendarScope;
import fr.ece.project_management_service.planification.dtos.request.CalendarCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.CalendarExceptionCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.CalendarExceptionResponse;
import fr.ece.project_management_service.planification.dtos.response.CalendarResponse;
import fr.ece.project_management_service.planification.entities.Calendar;
import fr.ece.project_management_service.planification.entities.CalendarException;
import fr.ece.project_management_service.planification.mapper.CalendarExceptionMapper;
import fr.ece.project_management_service.planification.mapper.CalendarMapper;
import fr.ece.project_management_service.planification.repository.CalendarExceptionRepository;
import fr.ece.project_management_service.planification.repository.CalendarRepository;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de calendriers (PMS-PLAN-004/005). */
@ExtendWith(MockitoExtension.class)
class CalendarServiceProviderTest {

  @Mock private CalendarRepository calendarRepository;
  @Mock private CalendarExceptionRepository calendarExceptionRepository;
  @Mock private PlanificationAuthorization authorization;
  @Mock private CalendarMapper calendarMapper;
  @Mock private CalendarExceptionMapper exceptionMapper;
  @Mock private AuditEventPublisher auditPublisher;

  private CalendarServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new CalendarServiceProvider(
            calendarRepository,
            calendarExceptionRepository,
            authorization,
            calendarMapper,
            exceptionMapper,
            auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createPersistsCalendarAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(calendarRepository.save(any(Calendar.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(calendarMapper.toResponse(any(Calendar.class)))
        .thenReturn(
            new CalendarResponse(
                UUID.randomUUID(),
                projectId,
                CalendarScope.PROJECT,
                null,
                "Europe/Paris",
                null,
                null,
                null));

    provider.create(
        projectId, new CalendarCreateRequest(CalendarScope.PROJECT, null, "Europe/Paris", null));

    ArgumentCaptor<Calendar> captor = ArgumentCaptor.forClass(Calendar.class);
    verify(calendarRepository).save(captor.capture());
    assertThat(captor.getValue().getScope()).isEqualTo(CalendarScope.PROJECT);
    assertThat(captor.getValue().getTimezone()).isEqualTo("Europe/Paris");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createExceptionRejectsEndBeforeStart() {
    UUID calendarId = UUID.randomUUID();
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireCalendar(projectId, calendarId)).thenReturn(new Calendar());
    Instant start = Instant.parse("2026-01-10T00:00:00Z");

    assertThatThrownBy(
            () ->
                provider.createException(
                    projectId,
                    calendarId,
                    new CalendarExceptionCreateRequest(start, start.minusSeconds(3600), "HOLIDAY")))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(calendarExceptionRepository, never()).save(any());
  }

  @Test
  void createExceptionPersistsAndAudits() {
    UUID calendarId = UUID.randomUUID();
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireCalendar(projectId, calendarId)).thenReturn(new Calendar());
    when(calendarExceptionRepository.save(any(CalendarException.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(exceptionMapper.toResponse(any(CalendarException.class)))
        .thenReturn(
            new CalendarExceptionResponse(
                UUID.randomUUID(),
                calendarId,
                Instant.now(),
                Instant.now(),
                "HOLIDAY",
                null,
                null));
    Instant start = Instant.parse("2026-01-10T00:00:00Z");

    provider.createException(
        projectId,
        calendarId,
        new CalendarExceptionCreateRequest(start, start.plusSeconds(3600), "HOLIDAY"));

    ArgumentCaptor<CalendarException> captor = ArgumentCaptor.forClass(CalendarException.class);
    verify(calendarExceptionRepository).save(captor.capture());
    assertThat(captor.getValue().getCalendarId()).isEqualTo(calendarId);
    assertThat(captor.getValue().getType()).isEqualTo("HOLIDAY");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void deleteSoftDeletesCalendar() {
    UUID calendarId = UUID.randomUUID();
    Calendar calendar = new Calendar();
    calendar.setProjectId(projectId);
    calendar.setScope(CalendarScope.TEAM);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireCalendar(projectId, calendarId)).thenReturn(calendar);
    when(calendarRepository.save(any(Calendar.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, calendarId);

    assertThat(calendar.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }
}
