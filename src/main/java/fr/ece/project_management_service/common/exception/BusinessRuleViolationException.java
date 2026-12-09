package fr.ece.project_management_service.common.exception;

import fr.ece.project_management_service.configs.error.ErrorCode;

/**
 * Violation d'une règle métier (422) : la requête est bien formée mais l'état du domaine l'interdit
 * (par exemple cycle WBS interdit) — voir BP-019.
 */
public class BusinessRuleViolationException extends BusinessException {

  public BusinessRuleViolationException(String message) {
    super(ErrorCode.UNPROCESSABLE_ENTITY, message);
  }
}
