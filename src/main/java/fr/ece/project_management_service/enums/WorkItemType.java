package fr.ece.project_management_service.enums;

/**
 * Type d'un élément de la structure de découpage (WBS) — tâche, sous-tâche ou jalon.
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : détail à confirmer avec le module {@code wbs}
 * (DB_MODEL.md, table {@code work_item}).
 */
public enum WorkItemType {
  TASK,
  SUBTASK,
  MILESTONE
}
