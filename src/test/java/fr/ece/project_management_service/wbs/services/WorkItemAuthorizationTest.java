package fr.ece.project_management_service.wbs.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.wbs.entities.Milestone;
import fr.ece.project_management_service.wbs.entities.WorkItem;
import fr.ece.project_management_service.wbs.repository.MilestoneRepository;
import fr.ece.project_management_service.wbs.repository.WorkItemRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Contrôles d'accès et de cloisonnement projet du module {@code wbs} (SEC-016/017). */
@ExtendWith(MockitoExtension.class)
class WorkItemAuthorizationTest {

  @Mock private ProjectService projectService;
  @Mock private CurrentActor currentActor;
  @Mock private WorkItemRepository workItemRepository;
  @Mock private MilestoneRepository milestoneRepository;
  @Mock private AuthorizationService authorizationService;

  private WorkItemAuthorization authorization;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    authorization =
        new WorkItemAuthorization(
            projectService,
            currentActor,
            workItemRepository,
            milestoneRepository,
            authorizationService);
    projectId = UUID.randomUUID();
  }

  private WorkItem workItem(UUID id, UUID ownerProjectId) {
    WorkItem item = new WorkItem();
    item.setId(id);
    item.setProjectId(ownerProjectId);
    return item;
  }

  @Test
  void requireProjectAccessDeniesWhenNotAccessible() {
    when(currentActor.userId()).thenReturn("bob");
    when(projectService.isAccessible(projectId, "bob")).thenReturn(false);

    assertThatThrownBy(() -> authorization.requireProjectAccess(projectId))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void requireProjectAccessAllowsWhenAccessible() {
    when(currentActor.userId()).thenReturn("alice");
    when(projectService.isAccessible(projectId, "alice")).thenReturn(true);

    authorization.requireProjectAccess(projectId);
  }

  @Test
  void requireWorkItemReturnsItemOfProject() {
    UUID id = UUID.randomUUID();
    WorkItem item = workItem(id, projectId);
    when(workItemRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(item));

    assertThat(authorization.requireWorkItem(projectId, id)).isSameAs(item);
  }

  @Test
  void requireWorkItemHidesItemFromAnotherProject() {
    UUID id = UUID.randomUUID();
    when(workItemRepository.findByIdAndDeletedAtIsNull(id))
        .thenReturn(Optional.of(workItem(id, UUID.randomUUID())));

    assertThatThrownBy(() -> authorization.requireWorkItem(projectId, id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void requireWorkItemThrowsWhenAbsent() {
    UUID id = UUID.randomUUID();
    when(workItemRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authorization.requireWorkItem(projectId, id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void requireMilestoneHidesMilestoneFromAnotherProject() {
    UUID id = UUID.randomUUID();
    Milestone milestone = new Milestone();
    milestone.setId(id);
    milestone.setProjectId(UUID.randomUUID());
    when(milestoneRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(milestone));

    assertThatThrownBy(() -> authorization.requireMilestone(projectId, id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void requireAuthorizedDelegatesToChainWithProjectContext() {
    UUID workItemId = UUID.randomUUID();

    authorization.requireAuthorized("wbs.item.read", "WBS_ITEM", workItemId.toString(), projectId);

    verify(authorizationService)
        .requirePermission(
            "wbs.item.read", "WBS_ITEM", workItemId.toString(), null, projectId, Map.of());
  }

  @Test
  void requireAuthorizedPropagatesChainDenial() {
    doThrow(new AccessDeniedException("refus"))
        .when(authorizationService)
        .requirePermission(anyString(), anyString(), any(), any(), any(), any());

    assertThatThrownBy(
            () -> authorization.requireAuthorized("wbs.item.create", "WBS_ITEM", null, projectId))
        .isInstanceOf(AccessDeniedException.class);
  }
}
