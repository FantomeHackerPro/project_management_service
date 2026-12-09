package fr.ece.project_management_service.common.exception;

import fr.ece.project_management_service.configs.error.ErrorCode;

/** Conflit métier (409), par exemple unicité violée ou état incompatible — voir BP-019. */
public class ConflictException extends BusinessException {

  public ConflictException(String message) {
    super(ErrorCode.CONFLICT, message);
  }
}
