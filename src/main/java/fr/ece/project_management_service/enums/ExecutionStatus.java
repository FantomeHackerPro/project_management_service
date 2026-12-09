package fr.ece.project_management_service.enums;

/**
 * Statut d'avancement d'une activité lors de son exécution (PMS-EXEC-001).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-005) : les transitions autorisées seront codées en
 * machine à états dans le provider du module {@code execution}.
 */
public enum ExecutionStatus {
  TODO,
  IN_PROGRESS,
  BLOCKED,
  DONE
}
