package fr.ece.project_management_service.reporting.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Sérialisation CSV du module {@code reporting} (OQ-010, PMS-REP-004). */
class CsvExporterTest {

  private final CsvExporter exporter = new CsvExporter();

  @Test
  void exposesFormatMetadata() {
    assertThat(exporter.format()).isEqualTo(ExportFormat.CSV);
    assertThat(exporter.contentType()).isEqualTo("text/csv");
    assertThat(exporter.fileExtension()).isEqualTo("csv");
  }

  @Test
  void exportsHeaderAndRows() {
    ExportDataset dataset =
        new ExportDataset(
            "schedule", List.of("a", "b"), List.of(List.of("1", "2"), List.of("3", "4")));

    String csv = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(csv).isEqualTo("a,b\n1,2\n3,4\n");
  }

  @Test
  void escapesCommaQuoteAndNewlinePerRfc4180() {
    ExportDataset dataset =
        new ExportDataset(
            "report",
            List.of("name"),
            List.of(List.of("a,b"), List.of("he\"llo"), List.of("line1\nline2")));

    String csv = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(csv).isEqualTo("name\n\"a,b\"\n\"he\"\"llo\"\n\"line1\nline2\"\n");
  }

  @Test
  void rendersNullAsEmptyCell() {
    ExportDataset dataset =
        new ExportDataset("report", List.of("a", "b"), List.of(Arrays.asList("x", null)));

    String csv = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(csv).isEqualTo("a,b\nx,\n");
  }
}
