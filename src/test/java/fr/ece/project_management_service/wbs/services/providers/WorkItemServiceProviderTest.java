package fr.ece.project_management_service.wbs.services.providers;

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
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemMoveRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.entities.WorkItem;
import fr.ece.project_management_service.wbs.mapper.WorkItemMapper;
import fr.ece.project_management_service.wbs.repository.WorkItemRepository;
import fr.ece.project_management_service.wbs.services.WorkItemAuthorization;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/** Règles métier du provider WBS (PMS-WBS-001..005, CON-004). */
@ExtendWith(MockitoExtension.class)
class WorkItemServiceProviderTest {

  @Mock private WorkItemRepository workItemRepository;
  @Mock private WorkItemAuthorization authorization;
  @Mock private WorkItemMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private WorkItemServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new WorkItemServiceProvider(workItemRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  private WorkItem item(UUID id, UUID parentId) {
    WorkItem item = new WorkItem();
    item.setId(id);
    item.setProjectId(projectId);
    item.setParentId(parentId);
    item.setType(WorkItemType.TASK);
    item.setName("T");
    item.setStatus(WorkItemStatus.TODO);
    return item;
  }

  private WorkItemResponse response(UUID id) {
    return new WorkItemResponse(
        id,
        projectId,
        null,
        WorkItemType.TASK,
        "T",
        null,
        null,
        null,
        null,
        WorkItemStatus.TODO,
        0,
        null,
        null);
  }

  @Test
  void createAppendsAtEndOfSiblings() {
    when(authorization.actorId()).thenReturn("alice");
    when(workItemRepository.findByProjectIdAndParentIdIsNullAndDeletedAtIsNullOrderBySortOrderAsc(
            projectId))
        .thenReturn(List.of(item(UUID.randomUUID(), null), item(UUID.randomUUID(), null)));
    when(workItemRepository.save(any(WorkItem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(WorkItem.class))).thenReturn(response(UUID.randomUUID()));

    provider.create(
        projectId, new WorkItemCreateRequest(null, WorkItemType.TASK, "T", null, null, null, null));

    ArgumentCaptor<WorkItem> captor = ArgumentCaptor.forClass(WorkItem.class);
    verify(workItemRepository).save(captor.capture());
    assertThat(captor.getValue().getSortOrder()).isEqualTo(2);
    assertThat(captor.getValue().getStatus()).isEqualTo(WorkItemStatus.TODO);
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsMissingParent() {
    when(authorization.actorId()).thenReturn("alice");
    UUID parentId = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("absent"))
        .when(authorization)
        .requireWorkItem(projectId, parentId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new WorkItemCreateRequest(
                        parentId, WorkItemType.TASK, "T", null, null, null, null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(workItemRepository, never()).save(any());
  }

  @Test
  void moveRejectsSelfAsParent() {
    UUID id = UUID.randomUUID();
    WorkItem target = item(id, null);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, id)).thenReturn(target);

    assertThatThrownBy(() -> provider.move(projectId, id, new WorkItemMoveRequest(id, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(workItemRepository, never()).saveAll(any());
  }

  @Test
  void moveRejectsDescendantAsNewParent() {
    UUID ancestorId = UUID.randomUUID();
    UUID descendantId = UUID.randomUUID();
    WorkItem ancestor = item(ancestorId, null);
    WorkItem descendant = item(descendantId, ancestorId);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, ancestorId)).thenReturn(ancestor);
    when(authorization.requireWorkItem(projectId, descendantId)).thenReturn(descendant);
    when(workItemRepository.findByIdAndDeletedAtIsNull(descendantId))
        .thenReturn(Optional.of(descendant));

    assertThatThrownBy(
            () -> provider.move(projectId, ancestorId, new WorkItemMoveRequest(descendantId, null)))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(workItemRepository, never()).saveAll(any());
  }

  @Test
  void moveReordersWithinSameParent() {
    UUID id = UUID.randomUUID();
    UUID siblingId = UUID.randomUUID();
    WorkItem moved = item(id, null);
    WorkItem sibling = item(siblingId, null);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, id)).thenReturn(moved);
    when(workItemRepository.findByProjectIdAndParentIdIsNullAndDeletedAtIsNullOrderBySortOrderAsc(
            projectId))
        .thenReturn(List.of(sibling, moved));
    when(workItemRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(WorkItem.class))).thenReturn(response(id));

    provider.move(projectId, id, new WorkItemMoveRequest(null, 0));

    assertThat(moved.getSortOrder()).isZero();
    assertThat(sibling.getSortOrder()).isEqualTo(1);
  }

  @Test
  void deleteRejectsItemThatStillHasChildren() {
    UUID id = UUID.randomUUID();
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, id)).thenReturn(item(id, null));
    when(workItemRepository.existsByProjectIdAndParentIdAndDeletedAtIsNull(projectId, id))
        .thenReturn(true);

    assertThatThrownBy(() -> provider.delete(projectId, id))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(workItemRepository, never()).save(any());
  }

  @Test
  void deleteSoftDeletesItem() {
    UUID id = UUID.randomUUID();
    WorkItem target = item(id, null);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, id)).thenReturn(target);
    when(workItemRepository.existsByProjectIdAndParentIdAndDeletedAtIsNull(projectId, id))
        .thenReturn(false);
    when(workItemRepository.save(any(WorkItem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, id);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void updateAppliesAttributesAndAudits() {
    UUID id = UUID.randomUUID();
    WorkItem target = item(id, null);
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireWorkItem(projectId, id)).thenReturn(target);
    when(workItemRepository.save(any(WorkItem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(WorkItem.class))).thenReturn(response(id));

    provider.update(
        projectId,
        id,
        new WorkItemUpdateRequest(
            WorkItemType.SUBTASK, "N", "d", null, null, null, WorkItemStatus.DONE));

    assertThat(target.getType()).isEqualTo(WorkItemType.SUBTASK);
    assertThat(target.getStatus()).isEqualTo(WorkItemStatus.DONE);
  }

  @Test
  void listMapsPage() {
    when(workItemRepository.findByProjectIdAndDeletedAtIsNull(eq(projectId), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(item(UUID.randomUUID(), null))));
    when(mapper.toResponse(any(WorkItem.class))).thenReturn(response(UUID.randomUUID()));

    PageResponse<WorkItemResponse> page = provider.list(projectId, null, null, null);

    assertThat(page.content()).hasSize(1);
  }
}
