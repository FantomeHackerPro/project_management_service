package fr.ece.project_management_service.ressource.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.enums.ResourceType;
import fr.ece.project_management_service.ressource.dtos.request.ResourceCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import fr.ece.project_management_service.ressource.mapper.ResourceMapper;
import fr.ece.project_management_service.ressource.repository.ResourceRepository;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de ressources (PMS-RES-001). */
@ExtendWith(MockitoExtension.class)
class ResourceServiceProviderTest {

  @Mock private ResourceRepository resourceRepository;
  @Mock private ResourceAuthorization authorization;
  @Mock private ResourceMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ResourceServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new ResourceServiceProvider(resourceRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createPersistsAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(resourceRepository.save(any(Resource.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Resource.class)))
        .thenReturn(
            new ResourceResponse(
                UUID.randomUUID(),
                projectId,
                ResourceType.HUMAN,
                "Alice",
                BigDecimal.TEN,
                null,
                null,
                null,
                null,
                null));

    provider.create(
        projectId,
        new ResourceCreateRequest(ResourceType.HUMAN, "Alice", BigDecimal.TEN, null, null, null));

    ArgumentCaptor<Resource> captor = ArgumentCaptor.forClass(Resource.class);
    verify(resourceRepository).save(captor.capture());
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    assertThat(captor.getValue().getType()).isEqualTo(ResourceType.HUMAN);
    assertThat(captor.getValue().getName()).isEqualTo("Alice");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsUnknownCalendar() {
    when(authorization.actorId()).thenReturn("alice");
    UUID calendarId = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("Calendrier introuvable."))
        .when(authorization)
        .requireCalendar(projectId, calendarId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ResourceCreateRequest(
                        ResourceType.EQUIPMENT, "Grue", null, null, null, calendarId)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(resourceRepository, never()).save(any());
  }

  @Test
  void updateAppliesCapacityAndCalendar() {
    UUID id = UUID.randomUUID();
    Resource target = new Resource();
    target.setProjectId(projectId);
    target.setType(ResourceType.HUMAN);
    target.setName("Alice");
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireResource(projectId, id)).thenReturn(target);
    when(resourceRepository.save(any(Resource.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Resource.class)))
        .thenReturn(
            new ResourceResponse(
                id,
                projectId,
                ResourceType.HUMAN,
                "Alice",
                BigDecimal.ONE,
                null,
                null,
                null,
                null,
                null));

    provider.update(
        projectId,
        id,
        new ResourceUpdateRequest(
            ResourceType.HUMAN, "Alice", new BigDecimal("8.00"), null, null, null));

    assertThat(target.getCapacity()).isEqualByComparingTo("8.00");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void deleteSoftDeletesResource() {
    UUID id = UUID.randomUUID();
    Resource target = new Resource();
    target.setProjectId(projectId);
    target.setType(ResourceType.MATERIAL);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireResource(projectId, id)).thenReturn(target);
    when(resourceRepository.save(any(Resource.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, id);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createValidatesProjectAccess() {
    doThrow(new org.springframework.security.access.AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(eq(projectId));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new ResourceCreateRequest(ResourceType.HUMAN, "Alice", null, null, null, null)))
        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    verify(resourceRepository, never()).save(any());
  }
}
