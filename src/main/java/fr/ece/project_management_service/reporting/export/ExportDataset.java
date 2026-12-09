package fr.ece.project_management_service.reporting.export;

import java.util.List;

/**
 * Jeu de données tabulaire à exporter, indépendant du format.
 *
 * <p>Découple l'orchestration d'export ({@code ExportService}) des formats concrets ({@link
 * Exporter}) : une première ligne d'en-têtes et des lignes de valeurs textuelles.
 *
 * @param name nom logique du rapport (ex. {@code schedule})
 * @param headers en-têtes des colonnes
 * @param rows lignes de valeurs (mêmes dimensions que {@code headers})
 */
public record ExportDataset(String name, List<String> headers, List<List<String>> rows) {

  public ExportDataset {
    headers = headers == null ? List.of() : List.copyOf(headers);
    rows = rows == null ? List.of() : List.copyOf(rows);
  }
}
