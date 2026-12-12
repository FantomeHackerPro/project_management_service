package fr.ece.project_management_service.execution.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.enums.ExecutionStatus;
import fr.ece.project_management_service.execution.dtos.request.ExecutionUpdateCreateRequest;
import fr.ece.project_management_service.execution.dtos.response.ExecutionUpdateResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import fr.ece.project_management_service.execution.mapper.ExecutionUpdateMapper;
import fr.ece.project_management_service.execution.repository.ExecutionUpdateRepository;
import fr.ece.project_management_service.execution.services.ExecutionAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/**
 * Règles métier du provider de suivi d'exécution : transitions, saisie des données réelles et
 * contrôles d'accès.
 */
@ExtendWith(MockitoExtension.class)
class ExecutionUpdateServiceProviderTest {

  @Mock private ExecutionUpdateRepository repository;
  @Mock private ExecutionAuthorization authorization;
  @Mock private ExecutionUpdateMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ExecutionUpdateServiceProvider provider;
  private UUID projectId;
  private UUID workItemId;

  @BeforeEach
  void setUp() {
    provider =
        new ExecutionUpdateServiceProvider(repository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
    workItemId = UUID.randomUUID();
  }

  private ExecutionUpdateResponse response() {
    return new ExecutionUpdateResponse(
        UUID.randomUUID(),
        workItemId,
        new BigDecimal("50.00"),
        ExecutionStatus.IN_PROGRESS,
        null,
        null,
        "alice",
        Instant.now());
  }

  @Test
  void createPersistsAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(repository.findFirstByWorkItemIdAndDeletedAtIsNullOrderByCreatedAtDesc(workItemId))
        .thenReturn(Optional.empty());
    when(repository.save(any(ExecutionUpdate.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(ExecutionUpdate.class))).thenReturn(response());

    provider.create(
        projectId,
        new ExecutionUpdateCreateRequest(
            workItemId, new BigDecimal("50.00"), ExecutionStatus.IN_PROGRESS, null, null));

    ArgumentCaptor<ExecutionUpdate> captor = ArgumentCaptor.forClass(ExecutionUpdate.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getWorkItemId()).isEqualTo(workItemId);
    assertThat(captor.getValue().getStatus()).isEqualTo(ExecutionStatus.IN_PROGRESS);
    assertThat(captor.getValue().getAuthorUserId()).isEqualTo("alice");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsInvalidTransition() {
    when(authorization.actorId()).thenReturn("alice");
    ExecutionUpdate previous = new ExecutionUpdate();
    previous.setWorkItemId(workItemId);
    previous.setStatus(ExecutionStatus.DONE);
    when(repository.findFirstByWorkItemIdAndDeletedAtIsNullOrderByCreatedAtDesc(workItemId))
        .thenReturn(Optional.of(previous));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ExecutionUpdateCreateRequest(
                        workItemId,
                        new BigDecimal("10.00"),
                        ExecutionStatus.IN_PROGRESS,
                        null,
                        null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void createRejectsActualEndBeforeStart() {
    when(authorization.actorId()).thenReturn("alice");

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ExecutionUpdateCreateRequest(
                        workItemId,
                        new BigDecimal("10.00"),
                        ExecutionStatus.IN_PROGRESS,
                        Instant.parse("2026-06-10T00:00:00Z"),
                        Instant.parse("2026-06-01T00:00:00Z"))))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void createValidatesProjectAccess() {
    doThrow(new AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(eq(projectId));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ExecutionUpdateCreateRequest(
                        workItemId,
                        new BigDecimal("10.00"),
                        ExecutionStatus.IN_PROGRESS,
                        null,
                        null)))
        .isInstanceOf(AccessDeniedException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void createValidatesWorkItemScope() {
    when(authorization.actorId()).thenReturn("alice");
    doThrow(new ResourceNotFoundException("activité introuvable"))
        .when(authorization)
        .requireWorkItem(eq(projectId), eq(workItemId));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ExecutionUpdateCreateRequest(
                        workItemId,
                        new BigDecimal("10.00"),
                        ExecutionStatus.IN_PROGRESS,
                        null,
                        null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(repository, never()).save(any());
  }
}
