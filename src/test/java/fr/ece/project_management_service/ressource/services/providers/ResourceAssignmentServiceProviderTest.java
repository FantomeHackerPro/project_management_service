package fr.ece.project_management_service.ressource.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentCreateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceAssignmentResponse;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import fr.ece.project_management_service.ressource.mapper.ResourceAssignmentMapper;
import fr.ece.project_management_service.ressource.repository.ResourceAssignmentRepository;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider d'affectations de ressources (PMS-RES-002). */
@ExtendWith(MockitoExtension.class)
class ResourceAssignmentServiceProviderTest {

  @Mock private ResourceAssignmentRepository assignmentRepository;
  @Mock private ResourceAuthorization authorization;
  @Mock private ResourceAssignmentMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ResourceAssignmentServiceProvider provider;
  private UUID projectId;
  private UUID resourceId;

  @BeforeEach
  void setUp() {
    provider =
        new ResourceAssignmentServiceProvider(
            assignmentRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
    resourceId = UUID.randomUUID();
  }

  @Test
  void createRequiresExistingWorkItem() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("absent"))
        .when(authorization)
        .requireWorkItem(projectId, workItemId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    resourceId,
                    new ResourceAssignmentCreateRequest(
                        workItemId, BigDecimal.TEN, null, null, null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(assignmentRepository, never()).save(any());
  }

  @Test
  void createRejectsPeriodEndBeforeStart() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    Instant start = Instant.parse("2026-05-02T00:00:00Z");
    Instant end = Instant.parse("2026-05-01T00:00:00Z");

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    resourceId,
                    new ResourceAssignmentCreateRequest(
                        workItemId, BigDecimal.ONE, start, end, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(assignmentRepository, never()).save(any());
  }

  @Test
  void createPersistsAndAuditsAssignment() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    when(assignmentRepository.save(any(ResourceAssignment.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(ResourceAssignment.class)))
        .thenReturn(
            new ResourceAssignmentResponse(
                UUID.randomUUID(),
                resourceId,
                workItemId,
                BigDecimal.TEN,
                null,
                null,
                null,
                null,
                null));

    provider.create(
        projectId,
        resourceId,
        new ResourceAssignmentCreateRequest(workItemId, BigDecimal.TEN, null, null, null));

    ArgumentCaptor<ResourceAssignment> captor = ArgumentCaptor.forClass(ResourceAssignment.class);
    verify(assignmentRepository).save(captor.capture());
    assertThat(captor.getValue().getResourceId()).isEqualTo(resourceId);
    assertThat(captor.getValue().getWorkItemId()).isEqualTo(workItemId);
    assertThat(captor.getValue().getUnits()).isEqualByComparingTo(BigDecimal.TEN);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void deleteSoftDeletesAssignment() {
    UUID assignmentId = UUID.randomUUID();
    ResourceAssignment target = new ResourceAssignment();
    target.setResourceId(resourceId);
    target.setWorkItemId(UUID.randomUUID());
    target.setUnits(BigDecimal.ONE);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireAssignment(resourceId, assignmentId)).thenReturn(target);
    when(assignmentRepository.save(any(ResourceAssignment.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, resourceId, assignmentId);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }
}
