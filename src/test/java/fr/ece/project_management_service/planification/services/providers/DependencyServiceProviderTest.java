package fr.ece.project_management_service.planification.services.providers;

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
import fr.ece.project_management_service.enums.DependencyType;
import fr.ece.project_management_service.planification.dtos.request.DependencyCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.DependencyUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.DependencyResponse;
import fr.ece.project_management_service.planification.entities.Dependency;
import fr.ece.project_management_service.planification.mapper.DependencyMapper;
import fr.ece.project_management_service.planification.repository.DependencyRepository;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de dépendances (PMS-PLAN-002/003, CON-004). */
@ExtendWith(MockitoExtension.class)
class DependencyServiceProviderTest {

  @Mock private DependencyRepository dependencyRepository;
  @Mock private PlanificationAuthorization authorization;
  @Mock private DependencyMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private DependencyServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new DependencyServiceProvider(dependencyRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  private Dependency dependency(UUID predecessor, UUID successor, DependencyType type) {
    Dependency dependency = new Dependency();
    dependency.setId(UUID.randomUUID());
    dependency.setProjectId(projectId);
    dependency.setPredecessorId(predecessor);
    dependency.setSuccessorId(successor);
    dependency.setType(type);
    dependency.setLag(BigDecimal.ZERO);
    return dependency;
  }

  private DependencyResponse response(UUID id) {
    return new DependencyResponse(
        id,
        projectId,
        UUID.randomUUID(),
        UUID.randomUUID(),
        DependencyType.FS,
        BigDecimal.ZERO,
        null,
        null);
  }

  @Test
  void createRejectsTaskDependingOnItself() {
    when(authorization.actorId()).thenReturn("alice");
    UUID id = UUID.randomUUID();

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId, new DependencyCreateRequest(id, id, DependencyType.FS, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(dependencyRepository, never()).save(any());
  }

  @Test
  void createRejectsMissingWorkItem() {
    when(authorization.actorId()).thenReturn("alice");
    UUID predecessor = UUID.randomUUID();
    UUID successor = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("absent"))
        .when(authorization)
        .requireWorkItem(eq(projectId), any(UUID.class));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new DependencyCreateRequest(predecessor, successor, DependencyType.FS, null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(dependencyRepository, never()).save(any());
  }

  @Test
  void createRejectsDuplicateEdge() {
    when(authorization.actorId()).thenReturn("alice");
    UUID predecessor = UUID.randomUUID();
    UUID successor = UUID.randomUUID();
    when(dependencyRepository.existsByPredecessorIdAndSuccessorIdAndTypeAndDeletedAtIsNull(
            predecessor, successor, DependencyType.FS))
        .thenReturn(true);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new DependencyCreateRequest(predecessor, successor, DependencyType.FS, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void createRejectsCycle() {
    when(authorization.actorId()).thenReturn("alice");
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    when(dependencyRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(List.of(dependency(a, b, DependencyType.FS)));

    // Ajouter B → A fermerait le cycle A → B → A.
    assertThatThrownBy(
            () ->
                provider.create(
                    projectId, new DependencyCreateRequest(b, a, DependencyType.FS, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(dependencyRepository, never()).save(any());
  }

  @Test
  void createPersistsWithDefaultLagAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    UUID predecessor = UUID.randomUUID();
    UUID successor = UUID.randomUUID();
    when(dependencyRepository.findByProjectIdAndDeletedAtIsNull(projectId)).thenReturn(List.of());
    when(dependencyRepository.save(any(Dependency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Dependency.class))).thenReturn(response(UUID.randomUUID()));

    provider.create(
        projectId, new DependencyCreateRequest(predecessor, successor, DependencyType.SS, null));

    ArgumentCaptor<Dependency> captor = ArgumentCaptor.forClass(Dependency.class);
    verify(dependencyRepository).save(captor.capture());
    assertThat(captor.getValue().getLag()).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(captor.getValue().getType()).isEqualTo(DependencyType.SS);
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void updateAppliesTypeAndLag() {
    UUID id = UUID.randomUUID();
    Dependency target = dependency(UUID.randomUUID(), UUID.randomUUID(), DependencyType.FS);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireDependency(projectId, id)).thenReturn(target);
    when(dependencyRepository.save(any(Dependency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Dependency.class))).thenReturn(response(id));

    provider.update(projectId, id, new DependencyUpdateRequest(DependencyType.FF, BigDecimal.TEN));

    assertThat(target.getType()).isEqualTo(DependencyType.FF);
    assertThat(target.getLag()).isEqualByComparingTo(BigDecimal.TEN);
  }

  @Test
  void deleteSoftDeletesDependency() {
    UUID id = UUID.randomUUID();
    Dependency target = dependency(UUID.randomUUID(), UUID.randomUUID(), DependencyType.FS);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireDependency(projectId, id)).thenReturn(target);
    when(dependencyRepository.save(any(Dependency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, id);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }
}
