package fr.ece.project_management_service.configs.security;

import fr.ece.project_management_service.configs.error.ApiError;
import fr.ece.project_management_service.configs.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Gestionnaire 403 JSON (SEC-007 / Sécu §9).
 *
 * <p>Renvoie une erreur uniforme lorsqu'un utilisateur authentifié n'a pas les droits requis.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

  private final ObjectMapper objectMapper;

  public RestAccessDeniedHandler(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void handle(
      HttpServletRequest request,
      HttpServletResponse response,
      AccessDeniedException accessDeniedException)
      throws IOException {
    ApiError error = ApiError.of(ErrorCode.FORBIDDEN, "Accès refusé.", request.getRequestURI());
    response.setStatus(ErrorCode.FORBIDDEN.status().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getOutputStream(), error);
  }
}
