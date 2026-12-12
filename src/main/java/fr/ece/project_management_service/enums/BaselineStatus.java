package fr.ece.project_management_service.enums;

/**
 * Statut d'une baseline de planification (table {@code baseline}).
 *
 * <p>Valeurs <strong>provisoires</strong> : une baseline est créée en brouillon ({@code DRAFT})
 * puis approuvée ({@code APPROVED}). Plusieurs baselines approuvées peuvent coexister.
 */
public enum BaselineStatus {
  DRAFT,
  APPROVED
}
