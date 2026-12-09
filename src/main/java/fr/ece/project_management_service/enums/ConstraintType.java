package fr.ece.project_management_service.enums;

/**
 * Type de contrainte de date pesant sur une activité (table {@code constraint}).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-006) : la sémantique exacte sera confirmée avec le
 * moteur de planification ({@code SchedulingStrategy}).
 */
public enum ConstraintType {
  ASAP,
  ALAP,
  START_NO_EARLIER_THAN,
  START_NO_LATER_THAN,
  FINISH_NO_EARLIER_THAN,
  FINISH_NO_LATER_THAN
}
