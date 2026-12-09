package fr.ece.project_management_service.reporting.export;

/**
 * Abstraction d'export remplaçable (OQ-010, PMS-REP-004).
 *
 * <p>Le module orchestre la constitution du jeu de données et délègue la sérialisation à
 * l'implémentation du format demandé. L'ajout d'un format se fait par une nouvelle implémentation,
 * sans modifier l'orchestration (principe ouvert/fermé).
 */
public interface Exporter {

  /** Format pris en charge par cette implémentation. */
  ExportFormat format();

  /** Type MIME produit (ex. {@code text/csv}). */
  String contentType();

  /** Extension de fichier associée (ex. {@code csv}). */
  String fileExtension();

  /** Sérialise le jeu de données dans le format pris en charge. */
  byte[] export(ExportDataset dataset);
}
