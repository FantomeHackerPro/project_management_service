package fr.ece.project_management_service.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.configs.error.ApiError;
import fr.ece.project_management_service.configs.error.ErrorCode;
import fr.ece.project_management_service.configs.error.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Vérifie la traduction des exceptions métier transverses en réponses HTTP via l'advice de {@code
 * configs} (BP-019).
 */
class ExceptionMappingTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void resourceNotFoundMapsTo404() {
    ResponseEntity<ApiError> response =
        handler.handleBusiness(
            new ResourceNotFoundException("Organisation introuvable"), request());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("NOT_FOUND");
    assertThat(response.getBody().message()).isEqualTo("Organisation introuvable");
  }

  @Test
  void conflictMapsTo409() {
    ResponseEntity<ApiError> response =
        handler.handleBusiness(new ConflictException("Conflit d'unicité"), request());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("CONFLICT");
  }

  @Test
  void businessRuleViolationMapsTo422() {
    ResponseEntity<ApiError> response =
        handler.handleBusiness(new BusinessRuleViolationException("Cycle WBS interdit"), request());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("UNPROCESSABLE_ENTITY");
  }

  @Test
  void businessExceptionCarriesItsErrorCodeAndCause() {
    Throwable cause = new IllegalStateException("cause technique");
    BusinessException exception =
        new BusinessException(ErrorCode.DEPENDENCY_UNAVAILABLE, "Service indisponible", cause);

    assertThat(exception.errorCode()).isEqualTo(ErrorCode.DEPENDENCY_UNAVAILABLE);
    assertThat(exception.getCause()).isSameAs(cause);

    ResponseEntity<ApiError> response = handler.handleBusiness(exception, request());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("DEPENDENCY_UNAVAILABLE");
  }

  private MockHttpServletRequest request() {
    return new MockHttpServletRequest("GET", "/api/v1/resource");
  }
}
