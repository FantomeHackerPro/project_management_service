package fr.ece.project_management_service.configs.error;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

/** Traduction des exceptions en {@link ApiError} (BP-014 / BP-018 / BP-020). */
class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void businessExceptionUsesItsErrorCodeAndStatus() {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/organizations/42");

    ResponseEntity<ApiError> response =
        handler.handleBusiness(new ResourceNotFoundException("Organisation introuvable"), request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("NOT_FOUND");
    assertThat(response.getBody().path()).isEqualTo("/api/v1/organizations/42");
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void unexpectedExceptionDoesNotLeakInternals() {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/boom");

    ResponseEntity<ApiError> response =
        handler.handleUnexpected(new IllegalStateException("select * from secret_table"), request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
    assertThat(response.getBody().message()).doesNotContain("secret_table");
    assertThat(response.getBody().message()).isNotBlank();
  }
}
