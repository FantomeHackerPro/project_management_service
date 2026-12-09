package fr.ece.project_management_service.enums;

/**
 * Statut d'un élément WBS — activité, tâche, sous-tâche ou jalon (table {@code work_item}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : les transitions autorisées seront précisées
 * avec le module {@code wbs}. Le défaut à la création est {@link #TODO}.
 */
public enum WorkItemStatus {
  TODO,
  IN_PROGRESS,
  DONE
}
