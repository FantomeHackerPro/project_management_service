package fr.ece.project_management_service.integration.auth;

/**
 * Fournit un jeton d'accès technique pour les appels sortants du PMS (SEC-020 / KCB-006).
 *
 * <p>Chaque microservice dispose d'une identité de service dédiée ; les jetons sont obtenus via
 * Client Credentials avec des scopes/audiences minimaux, jamais avec l'identité d'un utilisateur.
 */
public interface ServiceTokenProvider {

  /**
   * Retourne un jeton d'accès technique valide.
   *
   * @return le jeton porteur (jamais journalisé)
   */
  String bearerToken();
}
