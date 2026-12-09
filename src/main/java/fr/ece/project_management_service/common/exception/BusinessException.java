package fr.ece.project_management_service.common.exception;

import fr.ece.project_management_service.configs.error.ErrorCode;

/**
 * Exception métier de base portant un {@link ErrorCode}.
 *
 * <p>Elle est traduite en réponse HTTP par le gestionnaire global d'exceptions (BP-019). Aucune
 * donnée technique interne ne doit être placée dans le message exposé au client.
 */
public class BusinessException extends RuntimeException {

  private final transient ErrorCode errorCode;

  public BusinessException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public BusinessException(ErrorCode errorCode, String message, Throwable cause) {
    super(message, cause);
    this.errorCode = errorCode;
  }

  public ErrorCode errorCode() {
    return errorCode;
  }
}
