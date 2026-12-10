package fr.ece.project_management_service.reporting.services.providers;

import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.reporting.config.ReportingProperties;
import fr.ece.project_management_service.reporting.dtos.response.ExportedReport;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewRow;
import fr.ece.project_management_service.reporting.export.ExportDataset;
import fr.ece.project_management_service.reporting.export.ExportFormat;
import fr.ece.project_management_service.reporting.export.Exporter;
import fr.ece.project_management_service.reporting.services.ExportService;
import fr.ece.project_management_service.reporting.services.ReportingAuthorization;
import fr.ece.project_management_service.reporting.services.ScheduleViewService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link ExportService} (PMS-REP-004/005).
 *
 * <p>La constitution du jeu de données est indépendante du format : la sérialisation est déléguée à
 * l'{@link Exporter} correspondant (CSV/JSON par défaut — OQ-010). Le <strong>partage
 * externe</strong> est désactivé par défaut : toute demande de partage tant que le drapeau est
 * inactif est refusée (PMS-REP-005).
 */
@Service
@Transactional(readOnly = true)
public class ExportServiceProvider implements ExportService {

  private static final String RESOURCE_TYPE = "REPORTING_EXPORT";
  private static final String ACTION = "reporting.export";

  private static final List<String> HEADERS =
      List.of(
          "workItemId",
          "name",
          "type",
          "status",
          "parentId",
          "plannedStart",
          "plannedEnd",
          "actualStart",
          "actualEnd",
          "progress",
          "endVarianceDays");

  private final ReportingAuthorization authorization;
  private final ScheduleViewService scheduleViewService;
  private final ReportingProperties properties;
  private final Map<ExportFormat, Exporter> exporters;

  public ExportServiceProvider(
      ReportingAuthorization authorization,
      ScheduleViewService scheduleViewService,
      ReportingProperties properties,
      List<Exporter> exporters) {
    this.authorization = authorization;
    this.scheduleViewService = scheduleViewService;
    this.properties = properties;
    this.exporters =
        exporters.stream()
            .collect(
                Collectors.toMap(Exporter::format, Function.identity(), (first, ignored) -> first));
  }

  @Override
  public ExportedReport export(UUID projectId, ExportFormat format, boolean share) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    ExportFormat resolved = format == null ? ExportFormat.CSV : format;
    Exporter exporter = exporters.get(resolved);
    if (exporter == null) {
      throw new BusinessRuleViolationException("Format d'export non pris en charge : " + resolved);
    }
    if (share && !properties.isExternalSharingEnabled()) {
      throw new BusinessRuleViolationException(
          "Le partage externe des rapports est désactivé (OQ-010).");
    }

    ScheduleViewResponse view = scheduleViewService.scheduleView(projectId, null, null);
    ExportDataset dataset = new ExportDataset("schedule", HEADERS, toRows(view.rows()));
    byte[] content = exporter.export(dataset);
    String filename = "schedule-" + projectId + "." + exporter.fileExtension();
    return new ExportedReport(
        filename, exporter.contentType(), content, properties.isExternalSharingEnabled());
  }

  private List<List<String>> toRows(List<ScheduleViewRow> rows) {
    return rows.stream().map(this::toRow).toList();
  }

  private List<String> toRow(ScheduleViewRow row) {
    return List.of(
        text(row.workItemId()),
        text(row.name()),
        text(row.type()),
        text(row.status()),
        text(row.parentId()),
        text(row.plannedStart()),
        text(row.plannedEnd()),
        text(row.actualStart()),
        text(row.actualEnd()),
        text(row.progress()),
        text(row.endVarianceDays()));
  }

  private String text(Object value) {
    return value == null ? "" : value.toString();
  }
}
