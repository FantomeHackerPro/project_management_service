package fr.ece.project_management_service.wbs.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneCreateRequest;
import fr.ece.project_management_service.wbs.dtos.response.MilestoneResponse;
import fr.ece.project_management_service.wbs.entities.Milestone;
import fr.ece.project_management_service.wbs.mapper.MilestoneMapper;
import fr.ece.project_management_service.wbs.repository.MilestoneRepository;
import fr.ece.project_management_service.wbs.services.WorkItemAuthorization;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/** Règles métier du provider de jalons (PMS-WBS-003). */
@ExtendWith(MockitoExtension.class)
class MilestoneServiceProviderTest {

  @Mock private MilestoneRepository milestoneRepository;
  @Mock private WorkItemAuthorization authorization;
  @Mock private MilestoneMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private MilestoneServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new MilestoneServiceProvider(milestoneRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  private MilestoneResponse response(UUID id) {
    return new MilestoneResponse(id, projectId, null, "M", Instant.now(), null, null);
  }

  @Test
  void createSavesMilestoneAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(milestoneRepository.save(any(Milestone.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Milestone.class))).thenReturn(response(UUID.randomUUID()));

    provider.create(projectId, new MilestoneCreateRequest(null, "M", Instant.now()));

    ArgumentCaptor<Milestone> captor = ArgumentCaptor.forClass(Milestone.class);
    verify(milestoneRepository).save(captor.capture());
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsWorkItemOutsideProject() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("absent"))
        .when(authorization)
        .requireWorkItem(projectId, workItemId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId, new MilestoneCreateRequest(workItemId, "M", Instant.now())))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void listMapsPage() {
    Milestone milestone = new Milestone();
    milestone.setId(UUID.randomUUID());
    milestone.setProjectId(projectId);
    when(milestoneRepository.findByProjectIdAndDeletedAtIsNull(eq(projectId), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(milestone)));
    when(mapper.toResponse(any(Milestone.class))).thenReturn(response(milestone.getId()));

    PageResponse<MilestoneResponse> page = provider.list(projectId, null, null, null);

    assertThat(page.content()).hasSize(1);
  }
}
