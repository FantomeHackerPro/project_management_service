package fr.ece.project_management_service.configs.web;

import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.configs.properties.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtre de corrélation (BP-036).
 *
 * <p>Lit l'en-tête de corrélation entrant, le valide (protection contre l'injection dans les logs),
 * ou en génère un nouveau. L'identifiant est placé dans le MDC pour toute la durée de la requête,
 * renvoyé dans la réponse, puis retiré.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

  /** Format accepté pour un identifiant de corrélation entrant. */
  private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

  private final String headerName;

  public CorrelationIdFilter(AppProperties properties) {
    this.headerName = properties.correlationId().header();
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String correlationId = resolve(request.getHeader(headerName));
    MDC.put(CorrelationId.MDC_KEY, correlationId);
    response.setHeader(headerName, correlationId);
    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove(CorrelationId.MDC_KEY);
    }
  }

  private String resolve(String candidate) {
    if (candidate != null && VALID.matcher(candidate).matches()) {
      return candidate;
    }
    return UUID.randomUUID().toString();
  }
}
