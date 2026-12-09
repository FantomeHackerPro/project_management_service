package fr.ece.project_management_service.configs.error;

import fr.ece.project_management_service.common.exception.BusinessException;
import fr.ece.project_management_service.configs.error.ApiError.FieldViolation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Gestion centralisée des exceptions (BP-018 / ARC-015).
 *
 * <p>Traduit toutes les exceptions en un {@link ApiError} uniforme. Les exceptions non maîtrisées
 * produisent une erreur interne générique : aucune stack trace, requête SQL ou nom de classe n'est
 * exposé au client (BP-020).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private static final String GENERIC_INTERNAL_MESSAGE =
      "Une erreur interne est survenue. Veuillez réessayer ultérieurement.";

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiError> handleBusiness(
      BusinessException exception, HttpServletRequest request) {
    ErrorCode code = exception.errorCode();
    return build(code, exception.getMessage(), request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    List<FieldViolation> details =
        exception.getBindingResult().getFieldErrors().stream()
            .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
            .toList();
    return build(
        ErrorCode.VALIDATION_ERROR, "La requête contient des champs invalides.", request, details);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiError> handleConstraint(
      ConstraintViolationException exception, HttpServletRequest request) {
    List<FieldViolation> details =
        exception.getConstraintViolations().stream()
            .map(
                violation ->
                    new FieldViolation(
                        violation.getPropertyPath().toString(), violation.getMessage()))
            .toList();
    return build(
        ErrorCode.VALIDATION_ERROR, "La requête contient des champs invalides.", request, details);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiError> handleUnreadable(
      HttpMessageNotReadableException exception, HttpServletRequest request) {
    return build(
        ErrorCode.BAD_REQUEST, "Le corps de la requête est illisible ou mal formé.", request);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ApiError> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
    return build(
        ErrorCode.METHOD_NOT_ALLOWED, "Méthode HTTP non supportée pour cette ressource.", request);
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ApiError> handleMediaTypeNotSupported(
      HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
    return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Type de média non supporté.", request);
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ApiError> handleNoResource(
      NoResourceFoundException exception, HttpServletRequest request) {
    return build(ErrorCode.NOT_FOUND, "La ressource demandée est introuvable.", request);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public void handleAccessDenied(AccessDeniedException exception) {
    // Rethrow : laisse la chaîne de sécurité traduire l'exception (RestAccessDeniedHandler → 403
    // JSON). Empêche le handler générique de la convertir à tort en erreur interne (SEC-007).
    throw exception;
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleUnexpected(
      Exception exception, HttpServletRequest request) {
    LOG.error(
        "Erreur interne non maîtrisée sur {} (correlationId={})",
        request.getRequestURI(),
        fr.ece.project_management_service.configs.logging.CorrelationId.current(),
        exception);
    return build(ErrorCode.INTERNAL_ERROR, GENERIC_INTERNAL_MESSAGE, request);
  }

  private ResponseEntity<ApiError> build(
      ErrorCode code, String message, HttpServletRequest request) {
    return build(code, message, request, List.of());
  }

  private ResponseEntity<ApiError> build(
      ErrorCode code, String message, HttpServletRequest request, List<FieldViolation> details) {
    ApiError body = ApiError.of(code, message, request.getRequestURI(), details);
    return ResponseEntity.status(code.status()).body(body);
  }
}
