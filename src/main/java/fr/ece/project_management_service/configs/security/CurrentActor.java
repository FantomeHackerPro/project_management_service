package fr.ece.project_management_service.configs.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Accès à l'identifiant de l'acteur authentifié (claim {@code sub} du jeton Keycloak).
 *
 * <p>Le PMS étant un Resource Server, l'identité de l'acteur provient exclusivement du jeton validé
 * par la chaîne de sécurité (KCB-004). Ce composant n'a aucune logique métier : il ne fait que
 * restituer l'identifiant externe de l'acteur courant, réutilisé par les providers pour les
 * contrôles d'isolation (SEC-016/017).
 */
@Component
public class CurrentActor {

  /**
   * Restitue l'identifiant externe de l'acteur authentifié.
   *
   * @throws AccessDeniedException si aucun acteur n'est authentifié (fail closed)
   */
  public String userId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      throw new AccessDeniedException("Aucun acteur authentifié.");
    }
    return authentication.getName();
  }
}
