package fr.ece.project_management_service.configs.security;

import fr.ece.project_management_service.configs.error.ApiError;
import fr.ece.project_management_service.configs.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Point d'entrée 401 JSON (SEC-006 / Sécu §9).
 *
 * <p>Renvoie une erreur uniforme lorsqu'aucun jeton valide n'est présent (absent, invalide, expiré,
 * mauvaise audience).
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper;

  public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException)
      throws IOException {
    ApiError error =
        ApiError.of(
            ErrorCode.UNAUTHORIZED,
            "Authentification requise ou jeton invalide.",
            request.getRequestURI());
    response.setStatus(ErrorCode.UNAUTHORIZED.status().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getOutputStream(), error);
  }
}
