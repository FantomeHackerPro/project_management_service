package fr.ece.project_management_service.reporting.controllers.api;

import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.reporting.dtos.response.ProjectDashboardResponse;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import fr.ece.project_management_service.reporting.services.DashboardService;
import fr.ece.project_management_service.reporting.services.ScheduleViewService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API REST des indicateurs et vues de reporting — PMS-REP-001/002/003. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/reports",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ReportRestController {

  private final DashboardService dashboardService;
  private final ScheduleViewService scheduleViewService;

  public ReportRestController(
      DashboardService dashboardService, ScheduleViewService scheduleViewService) {
    this.dashboardService = dashboardService;
    this.scheduleViewService = scheduleViewService;
  }

  @GetMapping
  public ProjectDashboardResponse dashboard(@PathVariable UUID projectId) {
    return dashboardService.projectDashboard(projectId);
  }

  @GetMapping("/schedule")
  public ScheduleViewResponse schedule(
      @PathVariable UUID projectId,
      @RequestParam(required = false) WorkItemStatus status,
      @RequestParam(required = false) WorkItemType type) {
    return scheduleViewService.scheduleView(projectId, status, type);
  }

  @GetMapping("/progress")
  public List<ProgressResponse> progress(@PathVariable UUID projectId) {
    return scheduleViewService.progressView(projectId);
  }
}
