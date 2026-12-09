package fr.ece.project_management_service.reporting.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.reporting.config.ReportingProperties;
import fr.ece.project_management_service.reporting.dtos.response.ExportedReport;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewRow;
import fr.ece.project_management_service.reporting.export.CsvExporter;
import fr.ece.project_management_service.reporting.export.ExportFormat;
import fr.ece.project_management_service.reporting.export.JsonExporter;
import fr.ece.project_management_service.reporting.services.ReportingAuthorization;
import fr.ece.project_management_service.reporting.services.ScheduleViewService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.ObjectMapper;

/** Export CSV/JSON et garde de partage du provider d'export (PMS-REP-004/005). */
@ExtendWith(MockitoExtension.class)
class ExportServiceProviderTest {

  @Mock private ReportingAuthorization authorization;
  @Mock private ScheduleViewService scheduleViewService;

  private ExportServiceProvider provider;
  private UUID projectId;
  private UUID workItemId;

  @BeforeEach
  void setUp() {
    provider =
        new ExportServiceProvider(
            authorization,
            scheduleViewService,
            new ReportingProperties(false),
            List.of(new CsvExporter(), new JsonExporter(new ObjectMapper())));
    projectId = UUID.randomUUID();
    workItemId = UUID.randomUUID();
  }

  private void stubView() {
    ScheduleViewRow row =
        new ScheduleViewRow(
            workItemId,
            "Tâche",
            WorkItemType.TASK,
            WorkItemStatus.TODO,
            null,
            Instant.parse("2026-06-01T00:00:00Z"),
            Instant.parse("2026-06-10T00:00:00Z"),
            null,
            null,
            new BigDecimal("50.00"),
            null);
    when(scheduleViewService.scheduleView(projectId, null, null))
        .thenReturn(new ScheduleViewResponse(projectId, 1, List.of(row)));
  }

  @Test
  void exportsCsvByDefault() {
    stubView();

    ExportedReport report = provider.export(projectId, null, false);

    assertThat(report.contentType()).isEqualTo("text/csv");
    assertThat(report.filename()).isEqualTo("schedule-" + projectId + ".csv");
    assertThat(report.externalSharingEnabled()).isFalse();
    String csv = new String(report.content(), StandardCharsets.UTF_8);
    assertThat(csv).startsWith("workItemId,name,type,status,");
    assertThat(csv).contains(workItemId.toString());
    assertThat(csv).contains("50.00");
  }

  @Test
  void exportsJsonWhenRequested() {
    stubView();

    ExportedReport report = provider.export(projectId, ExportFormat.JSON, false);

    assertThat(report.contentType()).isEqualTo("application/json");
    assertThat(report.filename()).isEqualTo("schedule-" + projectId + ".json");
    String json = new String(report.content(), StandardCharsets.UTF_8);
    assertThat(json).startsWith("[{");
    assertThat(json).contains("\"workItemId\":\"" + workItemId + "\"");
  }

  @Test
  void rejectsExternalSharingWhenDisabledByDefault() {
    assertThatThrownBy(() -> provider.export(projectId, ExportFormat.CSV, true))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void rejectsForeignProject() {
    doThrow(new AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(projectId);

    assertThatThrownBy(() -> provider.export(projectId, ExportFormat.CSV, false))
        .isInstanceOf(AccessDeniedException.class);
  }
}
