package fr.ece.project_management_service.enums;

/**
 * Type d'un budget (plusieurs budgets possibles par projet — PMS-FIN-001).
 *
 * <p>Valeurs <strong>provisoires</strong> (OQ-008). À confirmer avec le module {@code finance}.
 */
public enum BudgetType {
  INITIAL,
  REVISED,
  CONTINGENCY
}
