package fr.ece.project_management_service.configs.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Accès au jeton d'accès (JWT) brut de l'acteur authentifié.
 *
 * <p>Le PMS étant un Resource Server, le jeton transmis à Security Service est <strong>exactement
 * celui reçu et validé localement</strong> : il n'est ni reconstruit, ni décodé, ni échangé contre
 * un jeton de service.
 *
 * <p>Ce composant remet le jeton brut au seul client d'intégration ; le jeton n'est jamais
 * journalisé ni exposé dans une réponse API.
 */
@Component
public class CurrentAccessToken {

  /**
   * Restitue le JWT brut de l'acteur authentifié.
   *
   * @throws AccessDeniedException si aucun jeton d'accès utilisateur n'est disponible (fail closed)
   */
  public String value() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication instanceof JwtAuthenticationToken jwtToken && jwtToken.isAuthenticated()) {
      return jwtToken.getToken().getTokenValue();
    }
    throw new AccessDeniedException("Aucun jeton d'accès utilisateur disponible.");
  }
}
