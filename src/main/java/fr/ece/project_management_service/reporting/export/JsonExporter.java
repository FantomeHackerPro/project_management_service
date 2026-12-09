package fr.ece.project_management_service.reporting.export;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Export JSON (OQ-010, PMS-REP-004).
 *
 * <p>Représente chaque ligne comme un objet dont les clés sont les en-têtes du jeu de données ;
 * l'ordre des colonnes est conservé.
 */
@Component
public class JsonExporter implements Exporter {

  private final ObjectMapper objectMapper;

  public JsonExporter(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public ExportFormat format() {
    return ExportFormat.JSON;
  }

  @Override
  public String contentType() {
    return "application/json";
  }

  @Override
  public String fileExtension() {
    return "json";
  }

  @Override
  public byte[] export(ExportDataset dataset) {
    List<Map<String, String>> objects = new ArrayList<>();
    for (List<String> row : dataset.rows()) {
      Map<String, String> object = new LinkedHashMap<>();
      List<String> headers = dataset.headers();
      for (int i = 0; i < headers.size(); i++) {
        object.put(headers.get(i), i < row.size() ? row.get(i) : "");
      }
      objects.add(object);
    }
    return objectMapper.writeValueAsBytes(objects);
  }
}
