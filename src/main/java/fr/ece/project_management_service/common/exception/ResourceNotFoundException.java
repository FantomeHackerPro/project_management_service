package fr.ece.project_management_service.common.exception;

import fr.ece.project_management_service.configs.error.ErrorCode;

/** Ressource introuvable (404) — voir BP-019. */
public class ResourceNotFoundException extends BusinessException {

  public ResourceNotFoundException(String message) {
    super(ErrorCode.NOT_FOUND, message);
  }
}
