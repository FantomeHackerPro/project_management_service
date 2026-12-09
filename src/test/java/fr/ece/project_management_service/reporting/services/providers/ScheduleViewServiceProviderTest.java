package fr.ece.project_management_service.reporting.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.ExecutionStatus;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import fr.ece.project_management_service.execution.services.ProgressService;
import fr.ece.project_management_service.execution.services.VarianceService;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import fr.ece.project_management_service.reporting.services.ReportingAuthorization;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Vues de suivi et filtres non contournants du provider de reporting (PMS-REP-002/003). */
@ExtendWith(MockitoExtension.class)
class ScheduleViewServiceProviderTest {

  @Mock private ReportingAuthorization authorization;
  @Mock private WorkItemService workItemService;
  @Mock private VarianceService varianceService;
  @Mock private ProgressService progressService;

  private ScheduleViewServiceProvider provider;
  private UUID projectId;
  private UUID taskId;
  private UUID milestoneId;

  @BeforeEach
  void setUp() {
    provider =
        new ScheduleViewServiceProvider(
            authorization, workItemService, varianceService, progressService);
    projectId = UUID.randomUUID();
    taskId = UUID.randomUUID();
    milestoneId = UUID.randomUUID();
  }

  private WorkItemResponse workItem(UUID id, WorkItemType type, WorkItemStatus status) {
    return new WorkItemResponse(
        id,
        projectId,
        null,
        type,
        "Item",
        null,
        new BigDecimal("8"),
        Instant.parse("2026-06-01T00:00:00Z"),
        Instant.parse("2026-06-10T00:00:00Z"),
        status,
        0,
        Instant.now(),
        Instant.now());
  }

  private VarianceResponse variance(UUID id) {
    return new VarianceResponse(
        id,
        "Item",
        Instant.parse("2026-06-01T00:00:00Z"),
        Instant.parse("2026-06-10T00:00:00Z"),
        Instant.parse("2026-06-02T00:00:00Z"),
        Instant.parse("2026-06-14T00:00:00Z"),
        1L,
        4L,
        3L,
        ExecutionStatus.IN_PROGRESS,
        new BigDecimal("80.00"));
  }

  private void stubProject(List<WorkItemResponse> items) {
    when(workItemService.list(projectId, 0, PagingSupport.MAX_PAGE_SIZE, null))
        .thenReturn(
            new PageResponse<>(items, 0, PagingSupport.MAX_PAGE_SIZE, items.size(), 1, true, true));
  }

  @Test
  void buildsScheduleViewCombiningPlannedAndActual() {
    stubProject(
        List.of(
            workItem(taskId, WorkItemType.TASK, WorkItemStatus.TODO),
            workItem(milestoneId, WorkItemType.MILESTONE, WorkItemStatus.DONE)));
    when(varianceService.variances(projectId)).thenReturn(List.of(variance(taskId)));

    ScheduleViewResponse view = provider.scheduleView(projectId, null, null);

    assertThat(view.totalRows()).isEqualTo(2);
    assertThat(view.rows())
        .filteredOn(row -> row.workItemId().equals(taskId))
        .singleElement()
        .satisfies(
            row -> {
              assertThat(row.actualStart()).isNotNull();
              assertThat(row.endVarianceDays()).isEqualTo(4L);
              assertThat(row.progress()).isEqualByComparingTo("80.00");
            });
    assertThat(view.rows())
        .filteredOn(row -> row.workItemId().equals(milestoneId))
        .singleElement()
        .satisfies(row -> assertThat(row.actualStart()).isNull());
  }

  @Test
  void filtersByStatusWithinScope() {
    stubProject(
        List.of(
            workItem(taskId, WorkItemType.TASK, WorkItemStatus.TODO),
            workItem(milestoneId, WorkItemType.MILESTONE, WorkItemStatus.DONE)));
    when(varianceService.variances(projectId)).thenReturn(List.of());

    ScheduleViewResponse view = provider.scheduleView(projectId, WorkItemStatus.DONE, null);

    assertThat(view.rows()).extracting(row -> row.workItemId()).containsExactly(milestoneId);
  }

  @Test
  void filtersByTypeWithinScope() {
    stubProject(
        List.of(
            workItem(taskId, WorkItemType.TASK, WorkItemStatus.TODO),
            workItem(milestoneId, WorkItemType.MILESTONE, WorkItemStatus.DONE)));
    when(varianceService.variances(projectId)).thenReturn(List.of());

    ScheduleViewResponse view = provider.scheduleView(projectId, null, WorkItemType.MILESTONE);

    assertThat(view.rows()).extracting(row -> row.workItemId()).containsExactly(milestoneId);
  }

  @Test
  void progressViewIsScoped() {
    when(progressService.projectProgress(projectId))
        .thenReturn(
            List.of(
                new ProgressResponse(
                    taskId,
                    "Item",
                    null,
                    new BigDecimal("40.00"),
                    new BigDecimal("40.00"),
                    ExecutionStatus.IN_PROGRESS,
                    false)));

    List<ProgressResponse> view = provider.progressView(projectId);

    assertThat(view).hasSize(1);
    assertThat(view.get(0).progress()).isEqualByComparingTo("40.00");
  }

  @Test
  void rejectsForeignProject() {
    doThrow(new AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(projectId);

    assertThatThrownBy(() -> provider.scheduleView(projectId, null, null))
        .isInstanceOf(AccessDeniedException.class);
  }
}
