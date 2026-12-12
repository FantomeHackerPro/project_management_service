package fr.ece.project_management_service.enums;

/**
 * Type d'un élément de la structure de découpage (WBS) — tâche, sous-tâche ou jalon.
 *
 * <p>Valeurs <strong>provisoires</strong> : détail à confirmer avec le module {@code wbs} (table
 * {@code work_item}).
 */
public enum WorkItemType {
  TASK,
  SUBTASK,
  MILESTONE
}
