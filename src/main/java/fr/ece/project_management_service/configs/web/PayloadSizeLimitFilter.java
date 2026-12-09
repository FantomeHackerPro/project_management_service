package fr.ece.project_management_service.configs.web;

import fr.ece.project_management_service.configs.error.ApiError;
import fr.ece.project_management_service.configs.error.ErrorCode;
import fr.ece.project_management_service.configs.properties.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * Filtre de limitation de taille des requêtes entrantes (BP-020 / plan L1).
 *
 * <p>Rejette en {@code 413 Payload Too Large} toute requête dont l'en-tête {@code Content-Length}
 * dépasse la limite configurée, en renvoyant le format d'erreur unique. Les requêtes sans {@code
 * Content-Length} (corps fragmenté) ne sont pas mesurées ici ; la limite {@code
 * server.tomcat.max-http-form-post-size} reste en vigueur au niveau du conteneur.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class PayloadSizeLimitFilter extends OncePerRequestFilter {

  private final long maxSizeBytes;
  private final ObjectMapper objectMapper;

  public PayloadSizeLimitFilter(AppProperties properties, ObjectMapper objectMapper) {
    this.maxSizeBytes = properties.payload().maxSizeBytes();
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    long contentLength = request.getContentLengthLong();
    if (contentLength > maxSizeBytes) {
      ApiError error =
          ApiError.of(
              ErrorCode.PAYLOAD_TOO_LARGE,
              "Le corps de la requête dépasse la taille maximale autorisée.",
              request.getRequestURI());
      response.setStatus(ErrorCode.PAYLOAD_TOO_LARGE.status().value());
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      response.setCharacterEncoding("UTF-8");
      objectMapper.writeValue(response.getOutputStream(), error);
      return;
    }
    filterChain.doFilter(request, response);
  }
}
