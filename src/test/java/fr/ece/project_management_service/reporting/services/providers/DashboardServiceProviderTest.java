package fr.ece.project_management_service.reporting.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import fr.ece.project_management_service.finance.dtos.response.BudgetVarianceResponse;
import fr.ece.project_management_service.finance.services.BudgetVarianceService;
import fr.ece.project_management_service.reporting.dtos.response.ProjectDashboardResponse;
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

/** Indicateurs de synthèse du provider de tableau de bord (PMS-REP-001). */
@ExtendWith(MockitoExtension.class)
class DashboardServiceProviderTest {

  @Mock private ReportingAuthorization authorization;
  @Mock private WorkItemService workItemService;
  @Mock private ProgressService progressService;
  @Mock private VarianceService varianceService;
  @Mock private BudgetVarianceService budgetVarianceService;

  private DashboardServiceProvider provider;
  private UUID projectId;
  private UUID rootId;
  private UUID leafId;

  @BeforeEach
  void setUp() {
    provider =
        new DashboardServiceProvider(
            authorization,
            workItemService,
            progressService,
            varianceService,
            budgetVarianceService);
    projectId = UUID.randomUUID();
    rootId = UUID.randomUUID();
    leafId = UUID.randomUUID();
  }

  private WorkItemResponse workItem(
      UUID id, UUID parentId, WorkItemStatus status, WorkItemType type) {
    return new WorkItemResponse(
        id,
        projectId,
        parentId,
        type,
        "Item",
        null,
        new BigDecimal("8"),
        null,
        null,
        status,
        0,
        Instant.now(),
        Instant.now());
  }

  private ProgressResponse progress(
      UUID id, UUID parentId, BigDecimal own, BigDecimal effective, ExecutionStatus status) {
    return new ProgressResponse(id, "Item", parentId, own, effective, status, parentId == null);
  }

  private VarianceResponse variance(UUID id, Long endVarianceDays) {
    return new VarianceResponse(
        id,
        "Item",
        Instant.parse("2026-06-01T00:00:00Z"),
        Instant.parse("2026-06-10T00:00:00Z"),
        Instant.parse("2026-06-02T00:00:00Z"),
        Instant.parse("2026-06-14T00:00:00Z"),
        1L,
        endVarianceDays,
        3L,
        ExecutionStatus.IN_PROGRESS,
        new BigDecimal("80.00"));
  }

  @Test
  void computesScopedIndicators() {
    when(workItemService.list(projectId, 0, PagingSupport.MAX_PAGE_SIZE, null))
        .thenReturn(
            new PageResponse<>(
                List.of(
                    workItem(rootId, null, WorkItemStatus.TODO, WorkItemType.MILESTONE),
                    workItem(leafId, rootId, WorkItemStatus.DONE, WorkItemType.TASK)),
                0,
                PagingSupport.MAX_PAGE_SIZE,
                2,
                1,
                true,
                true));
    when(progressService.projectProgress(projectId))
        .thenReturn(
            List.of(
                progress(rootId, null, null, new BigDecimal("50.00"), ExecutionStatus.IN_PROGRESS),
                progress(
                    leafId,
                    rootId,
                    new BigDecimal("100.00"),
                    new BigDecimal("100.00"),
                    ExecutionStatus.DONE)));
    when(varianceService.variances(projectId))
        .thenReturn(List.of(variance(leafId, 3L), variance(rootId, null)));
    when(budgetVarianceService.computeVariance(projectId))
        .thenReturn(
            List.of(
                new BudgetVarianceResponse(
                    "EUR",
                    new BigDecimal("1000.00"),
                    new BigDecimal("0.00"),
                    new BigDecimal("800.00"),
                    new BigDecimal("200.00"))));

    ProjectDashboardResponse dashboard = provider.projectDashboard(projectId);

    assertThat(dashboard.projectId()).isEqualTo(projectId);
    assertThat(dashboard.totalWorkItems()).isEqualTo(2);
    assertThat(dashboard.workItemsByStatus()).containsEntry("TODO", 1L).containsEntry("DONE", 1L);
    assertThat(dashboard.overallProgress()).isEqualByComparingTo("50.00");
    assertThat(dashboard.startedWorkItems()).isEqualTo(2);
    assertThat(dashboard.completedWorkItems()).isEqualTo(1);
    assertThat(dashboard.lateWorkItems()).isEqualTo(1);
    assertThat(dashboard.budget()).hasSize(1);
    assertThat(dashboard.budget().get(0).currency()).isEqualTo("EUR");
    assertThat(dashboard.budget().get(0).variance()).isEqualByComparingTo("200.00");
  }

  @Test
  void overallProgressIsZeroWithoutRoot() {
    when(workItemService.list(projectId, 0, PagingSupport.MAX_PAGE_SIZE, null))
        .thenReturn(
            new PageResponse<>(List.of(), 0, PagingSupport.MAX_PAGE_SIZE, 0, 0, true, true));
    when(progressService.projectProgress(projectId)).thenReturn(List.of());
    when(varianceService.variances(projectId)).thenReturn(List.of());
    when(budgetVarianceService.computeVariance(projectId)).thenReturn(List.of());

    ProjectDashboardResponse dashboard = provider.projectDashboard(projectId);

    assertThat(dashboard.totalWorkItems()).isZero();
    assertThat(dashboard.overallProgress()).isEqualByComparingTo("0.00");
    assertThat(dashboard.budget()).isEmpty();
  }

  @Test
  void rejectsAccessToForeignProject() {
    doThrow(new AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(projectId);

    assertThatThrownBy(() -> provider.projectDashboard(projectId))
        .isInstanceOf(AccessDeniedException.class);
    verify(workItemService, never()).list(any(), any(), any(), any());
  }

  @Test
  void aggregationsAreScopedToRequestedProject() {
    when(workItemService.list(eq(projectId), eq(0), eq(PagingSupport.MAX_PAGE_SIZE), eq(null)))
        .thenReturn(
            new PageResponse<>(List.of(), 0, PagingSupport.MAX_PAGE_SIZE, 0, 0, true, true));
    when(progressService.projectProgress(projectId)).thenReturn(List.of());
    when(varianceService.variances(projectId)).thenReturn(List.of());
    when(budgetVarianceService.computeVariance(projectId)).thenReturn(List.of());

    provider.projectDashboard(projectId);

    verify(progressService).projectProgress(projectId);
    verify(varianceService).variances(projectId);
    verify(budgetVarianceService).computeVariance(projectId);
  }
}
