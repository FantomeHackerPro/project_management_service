package fr.ece.project_management_service.reporting.export;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.StringJoiner;
import org.springframework.stereotype.Component;

/**
 * Export CSV (OQ-010, PMS-REP-004).
 *
 * <p>Format ouvert par défaut. Les valeurs contenant un séparateur, un guillemet ou un saut de
 * ligne sont échappées selon la RFC 4180 (encadrement par des guillemets, guillemets doublés),
 * garantissant un fichier exploitable par un tableur.
 */
@Component
public class CsvExporter implements Exporter {

  private static final String SEPARATOR = ",";
  private static final String LINE_SEPARATOR = "\n";

  @Override
  public ExportFormat format() {
    return ExportFormat.CSV;
  }

  @Override
  public String contentType() {
    return "text/csv";
  }

  @Override
  public String fileExtension() {
    return "csv";
  }

  @Override
  public byte[] export(ExportDataset dataset) {
    StringBuilder builder = new StringBuilder();
    builder.append(renderRow(dataset.headers())).append(LINE_SEPARATOR);
    for (var row : dataset.rows()) {
      builder.append(renderRow(row)).append(LINE_SEPARATOR);
    }
    return builder.toString().getBytes(StandardCharsets.UTF_8);
  }

  private String renderRow(List<String> values) {
    StringJoiner joiner = new StringJoiner(SEPARATOR);
    for (String value : values) {
      joiner.add(escape(value));
    }
    return joiner.toString();
  }

  private String escape(String value) {
    if (value == null) {
      return "";
    }
    if (value.indexOf(SEPARATOR.charAt(0)) >= 0
        || value.indexOf('"') >= 0
        || value.indexOf('\n') >= 0
        || value.indexOf('\r') >= 0) {
      return '"' + value.replace("\"", "\"\"") + '"';
    }
    return value;
  }
}
