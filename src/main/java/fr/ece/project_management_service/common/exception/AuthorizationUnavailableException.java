package fr.ece.project_management_service.common.exception;

import fr.ece.project_management_service.configs.error.ErrorCode;

/**
 * Aucune décision d'autorisation exploitable n'a pu être obtenue auprès du Security Service.
 *
 * <p>Elle matérialise le <strong>fail closed</strong> : timeout, indisponibilité, erreur réseau,
 * 429, 5xx, réponse vide ou schéma inattendu empêchent l'opération protégée, qui échoue en
 * <strong>503</strong> contrôlé. Le refus d'une <em>décision explicite</em> {@code DENY} n'emprunte
 * pas cette exception : il se traduit par un 403.
 *
 * <p>Le message est stable et volontairement neutre : la cause technique (statut HTTP, exception
 * réseau, id de corrélation) est journalisée, jamais exposée au client.
 */
public class AuthorizationUnavailableException extends BusinessException {

  /** Message stable exposé au client, sans aucune donnée technique. */
  public static final String MESSAGE =
      "Impossible d'obtenir une décision d'autorisation. Veuillez réessayer ultérieurement.";

  public AuthorizationUnavailableException(Throwable cause) {
    super(ErrorCode.DEPENDENCY_UNAVAILABLE, MESSAGE, cause);
  }
}
