package fr.ece.project_management_service.integration.auth;

/**
 * Fournit un jeton d'accès technique pour les appels sortants du PMS.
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
