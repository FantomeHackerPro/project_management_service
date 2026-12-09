package fr.ece.project_management_service.enums;

/**
 * Statut d'une baseline de planification (table {@code baseline}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : une baseline est créée en brouillon ({@code
 * DRAFT}) puis approuvée ({@code APPROVED}). Plusieurs baselines approuvées peuvent coexister
 * (CON-004 / PMS-PLAN-010).
 */
public enum BaselineStatus {
  DRAFT,
  APPROVED
}
