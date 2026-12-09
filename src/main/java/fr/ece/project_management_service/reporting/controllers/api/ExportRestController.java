package fr.ece.project_management_service.reporting.controllers.api;

import fr.ece.project_management_service.reporting.dtos.response.ExportedReport;
import fr.ece.project_management_service.reporting.export.ExportFormat;
import fr.ece.project_management_service.reporting.services.ExportService;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST d'export des rapports — PMS-REP-004/005.
 *
 * <p>Format CSV par défaut, JSON alternatif (OQ-010). Le partage externe ({@code share=true}) est
 * refusé tant qu'il n'est pas explicitement activé par l'exploitation.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/reports")
public class ExportRestController {

  private final ExportService exportService;

  public ExportRestController(ExportService exportService) {
    this.exportService = exportService;
  }

  @GetMapping("/export")
  public ResponseEntity<byte[]> export(
      @PathVariable UUID projectId,
      @RequestParam(required = false) String format,
      @RequestParam(defaultValue = "false") boolean share) {
    ExportedReport report =
        exportService.export(projectId, ExportFormat.fromNullable(format), share);
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + report.filename() + "\"")
        .contentType(MediaType.parseMediaType(report.contentType()))
        .body(report.content());
  }
}
