package fr.ece.project_management_service.reporting.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

/** Sérialisation JSON du module {@code reporting} (OQ-010, PMS-REP-004). */
class JsonExporterTest {

  private final JsonExporter exporter = new JsonExporter(new ObjectMapper());

  @Test
  void exposesFormatMetadata() {
    assertThat(exporter.format()).isEqualTo(ExportFormat.JSON);
    assertThat(exporter.contentType()).isEqualTo("application/json");
    assertThat(exporter.fileExtension()).isEqualTo("json");
  }

  @Test
  void exportsObjectsKeyedByHeaderPreservingOrder() {
    ExportDataset dataset =
        new ExportDataset("schedule", List.of("id", "name"), List.of(List.of("1", "A")));

    String json = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(json).isEqualTo("[{\"id\":\"1\",\"name\":\"A\"}]");
  }

  @Test
  void padsShortRowsWithEmptyStrings() {
    ExportDataset dataset =
        new ExportDataset("schedule", List.of("id", "name"), List.of(List.of("1")));

    String json = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(json).isEqualTo("[{\"id\":\"1\",\"name\":\"\"}]");
  }

  @Test
  void exportsEmptyDatasetAsEmptyArray() {
    ExportDataset dataset = new ExportDataset("schedule", List.of("id"), List.of());

    String json = new String(exporter.export(dataset), StandardCharsets.UTF_8);

    assertThat(json).isEqualTo("[]");
  }
}
