package fr.ece.project_management_service.enums;

/**
 * Statut d'une organisation (voir DB_MODEL.md, table {@code organization}).
 *
 * <p>Valeurs <strong>provisoires</strong> : les statuts et transitions exacts sont un point ouvert
 * (OQ-005, PMS §18.2). À confirmer lors de l'implémentation du module {@code organisation}.
 */
public enum OrganizationStatus {
  ACTIVE,
  ARCHIVED
}
