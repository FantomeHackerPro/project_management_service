package fr.ece.project_management_service.enums;

/**
 * Statut d'un projet (table {@code project}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : cycle brouillon / actif / archivé
 * (PMS-PRJ-004).
 */
public enum ProjectStatus {
  DRAFT,
  ACTIVE,
  ARCHIVED
}
