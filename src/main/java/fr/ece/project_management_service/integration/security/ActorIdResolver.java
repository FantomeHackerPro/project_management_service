package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.integration.identity.IdentityProfile;

/**
 * Résolution de l'{@code actorId} transmis au Security Service (SEC-INT-F-004, PRD §10).
 *
 * <p>L'identifiant de l'acteur provient <strong>exclusivement</strong> d'un contexte authentifié :
 * le claim {@code sub} d'un JWT déjà validé localement (signature, issuer, {@code exp}/{@code nbf},
 * audience) et/ou d'une correspondance d'identité stable et documentée obtenue auprès d'Identity.
 * Une valeur fournie par le frontend n'est <strong>jamais</strong> utilisée.
 *
 * <p>Point d'extension <strong>OPEN-01</strong> : le choix du claim de référence (identifiant
 * Keycloak {@code sub} ou identifiant métier ASPEN) est isolé ici, seule implémentation à faire
 * évoluer lorsqu'il sera tranché.
 */
public interface ActorIdResolver {

  /**
   * Résout l'identifiant ASPEN stable de l'acteur à partir du sujet authentifié et de sa
   * correspondance d'identité.
   *
   * @param subject claim {@code sub} du JWT validé (jamais une valeur d'origine frontend)
   * @param profile correspondance d'identité résolue auprès d'Identity pour ce sujet
   * @return l'identifiant ASPEN stable si la correspondance l'expose, sinon le sujet authentifié
   */
  String resolve(String subject, IdentityProfile profile);
}
