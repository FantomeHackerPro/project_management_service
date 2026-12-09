package fr.ece.project_management_service.planification.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.enums.ConstraintType;
import fr.ece.project_management_service.planification.dtos.request.ConstraintCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.ConstraintUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.ConstraintResponse;
import fr.ece.project_management_service.planification.entities.Constraint;
import fr.ece.project_management_service.planification.mapper.ConstraintMapper;
import fr.ece.project_management_service.planification.repository.ConstraintRepository;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de contraintes (PMS-PLAN-006). */
@ExtendWith(MockitoExtension.class)
class ConstraintServiceProviderTest {

  @Mock private ConstraintRepository constraintRepository;
  @Mock private PlanificationAuthorization authorization;
  @Mock private ConstraintMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ConstraintServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new ConstraintServiceProvider(constraintRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createRequiresExistingWorkItem() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    org.mockito.Mockito.doThrow(new ResourceNotFoundException("absent"))
        .when(authorization)
        .requireWorkItem(projectId, workItemId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ConstraintCreateRequest(
                        workItemId, ConstraintType.ASAP, Instant.now(), null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(constraintRepository, never()).save(any());
  }

  @Test
  void createPersistsAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    Instant date = Instant.parse("2026-03-01T09:00:00Z");
    when(constraintRepository.save(any(Constraint.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Constraint.class)))
        .thenReturn(
            new ConstraintResponse(
                UUID.randomUUID(),
                projectId,
                workItemId,
                ConstraintType.START_NO_EARLIER_THAN,
                date,
                null,
                null,
                null));

    provider.create(
        projectId,
        new ConstraintCreateRequest(workItemId, ConstraintType.START_NO_EARLIER_THAN, date, null));

    ArgumentCaptor<Constraint> captor = ArgumentCaptor.forClass(Constraint.class);
    verify(constraintRepository).save(captor.capture());
    assertThat(captor.getValue().getWorkItemId()).isEqualTo(workItemId);
    assertThat(captor.getValue().getType()).isEqualTo(ConstraintType.START_NO_EARLIER_THAN);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void updateAppliesTypeAndDate() {
    UUID id = UUID.randomUUID();
    Constraint target = new Constraint();
    target.setProjectId(projectId);
    target.setWorkItemId(UUID.randomUUID());
    target.setType(ConstraintType.ASAP);
    Instant newDate = Instant.parse("2026-04-01T09:00:00Z");
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireConstraint(projectId, id)).thenReturn(target);
    when(constraintRepository.save(any(Constraint.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Constraint.class)))
        .thenReturn(
            new ConstraintResponse(
                id,
                projectId,
                target.getWorkItemId(),
                ConstraintType.FINISH_NO_LATER_THAN,
                newDate,
                null,
                null,
                null));

    provider.update(
        projectId,
        id,
        new ConstraintUpdateRequest(ConstraintType.FINISH_NO_LATER_THAN, newDate, null));

    assertThat(target.getType()).isEqualTo(ConstraintType.FINISH_NO_LATER_THAN);
    assertThat(target.getConstraintDate()).isEqualTo(newDate);
  }

  @Test
  void deleteSoftDeletesConstraint() {
    UUID id = UUID.randomUUID();
    Constraint target = new Constraint();
    target.setProjectId(projectId);
    target.setType(ConstraintType.ASAP);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireConstraint(projectId, id)).thenReturn(target);
    when(constraintRepository.save(any(Constraint.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, id);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }
}
