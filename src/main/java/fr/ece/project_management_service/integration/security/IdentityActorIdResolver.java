package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.integration.identity.IdentityProfile;
import org.springframework.stereotype.Service;

/**
 * Implémentation par défaut de {@link ActorIdResolver} (MVP).
 *
 * <p>Elle reste déterministe (PRD §10) : l'identifiant métier ASPEN est préféré lorsqu'Identity
 * l'expose, sinon le claim {@code sub} du JWT validé sert de repli documenté tant que la
 * correspondance d'identité n'est pas finalisée (OQ-002 / OQ-B / OQ-C). Aucune valeur issue de la
 * requête cliente n'est lue.
 */
@Service
public class IdentityActorIdResolver implements ActorIdResolver {

  @Override
  public String resolve(String subject, IdentityProfile profile) {
    if (profile != null) {
      String businessIdentity = profile.userIdentityId();
      if (businessIdentity != null && !businessIdentity.isBlank()) {
        return businessIdentity;
      }
    }
    return subject;
  }
}
