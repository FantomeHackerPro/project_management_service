package fr.ece.project_management_service.planification.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.BaselineStatus;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.planification.dtos.request.BaselineCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import fr.ece.project_management_service.planification.entities.Baseline;
import fr.ece.project_management_service.planification.entities.BaselineItem;
import fr.ece.project_management_service.planification.mapper.BaselineMapper;
import fr.ece.project_management_service.planification.repository.BaselineItemRepository;
import fr.ece.project_management_service.planification.repository.BaselineRepository;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de baselines (PMS-PLAN-010). */
@ExtendWith(MockitoExtension.class)
class BaselineServiceProviderTest {

  @Mock private BaselineRepository baselineRepository;
  @Mock private BaselineItemRepository baselineItemRepository;
  @Mock private PlanificationAuthorization authorization;
  @Mock private BaselineMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private BaselineServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new BaselineServiceProvider(
            baselineRepository, baselineItemRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  private WorkItemResponse workItem(UUID id) {
    return new WorkItemResponse(
        id,
        projectId,
        null,
        WorkItemType.TASK,
        "Tâche",
        null,
        BigDecimal.valueOf(8),
        null,
        null,
        WorkItemStatus.TODO,
        0,
        null,
        null);
  }

  private BaselineResponse response(UUID id, int itemCount) {
    return new BaselineResponse(
        id, projectId, "v1", Instant.now(), "alice", BaselineStatus.DRAFT, itemCount, null, null);
  }

  @Test
  void createRejectsDuplicateVersionLabel() {
    when(authorization.actorId()).thenReturn("alice");
    when(baselineRepository.existsByProjectIdAndVersionLabelAndDeletedAtIsNull(projectId, "v1"))
        .thenReturn(true);

    assertThatThrownBy(() -> provider.create(projectId, new BaselineCreateRequest("v1", null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(baselineRepository, never()).save(any());
  }

  @Test
  void createFreezesItemsAndStartsAsDraft() {
    when(authorization.actorId()).thenReturn("alice");
    when(baselineRepository.save(any(Baseline.class)))
        .thenAnswer(
            invocation -> {
              Baseline baseline = invocation.getArgument(0);
              baseline.setId(UUID.randomUUID());
              return baseline;
            });
    when(authorization.allWorkItems(projectId))
        .thenReturn(List.of(workItem(UUID.randomUUID()), workItem(UUID.randomUUID())));
    when(mapper.toResponse(any(Baseline.class), anyLong()))
        .thenReturn(response(UUID.randomUUID(), 2));

    provider.create(projectId, new BaselineCreateRequest("v1", null));

    ArgumentCaptor<Baseline> baselineCaptor = ArgumentCaptor.forClass(Baseline.class);
    verify(baselineRepository).save(baselineCaptor.capture());
    assertThat(baselineCaptor.getValue().getStatus()).isEqualTo(BaselineStatus.DRAFT);
    assertThat(baselineCaptor.getValue().getAuthorUserId()).isEqualTo("alice");

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<BaselineItem>> itemsCaptor = ArgumentCaptor.forClass(List.class);
    verify(baselineItemRepository).saveAll(itemsCaptor.capture());
    assertThat(itemsCaptor.getValue()).hasSize(2);
    assertThat(itemsCaptor.getValue().get(0).getFrozenData()).containsKey("name");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void approveMovesDraftToApproved() {
    UUID id = UUID.randomUUID();
    Baseline baseline = new Baseline();
    baseline.setProjectId(projectId);
    baseline.setVersionLabel("v1");
    baseline.setStatus(BaselineStatus.DRAFT);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireBaseline(projectId, id)).thenReturn(baseline);
    when(baselineRepository.save(any(Baseline.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(baselineItemRepository.countByBaselineIdAndDeletedAtIsNull(id)).thenReturn(3L);
    when(mapper.toResponse(any(Baseline.class), eq(3L))).thenReturn(response(id, 3));

    provider.approve(projectId, id);

    assertThat(baseline.getStatus()).isEqualTo(BaselineStatus.APPROVED);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void approveRejectsAlreadyApprovedBaseline() {
    UUID id = UUID.randomUUID();
    Baseline baseline = new Baseline();
    baseline.setProjectId(projectId);
    baseline.setStatus(BaselineStatus.APPROVED);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireBaseline(projectId, id)).thenReturn(baseline);

    assertThatThrownBy(() -> provider.approve(projectId, id))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(baselineRepository, never()).save(any());
  }
}
