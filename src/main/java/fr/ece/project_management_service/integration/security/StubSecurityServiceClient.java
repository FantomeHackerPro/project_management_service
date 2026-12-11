package fr.ece.project_management_service.integration.security;

import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;

/**
 * Implémentation <strong>stub documentée</strong> du client Security, utilisée par défaut hors
 * environnement réel.
 *
 * <p>Elle n'effectue aucun appel réseau et renvoie une décision fixe paramétrée ({@code
 * app.integration.security.stub-decision}, {@code DENY} par défaut) : la valeur par défaut est donc
 * un refus, jamais une autorisation implicite. Le passage en environnement réel active {@link
 * RestSecurityServiceClient} ({@code app.integration.security.mode=rest}) et le démarrage échoue si
 * le stub subsiste hors profils {@code local}/{@code test} ({@code IntegrationStartupValidator}).
 */
public class StubSecurityServiceClient implements SecurityServiceClient {

  private final Decision fixed;

  public StubSecurityServiceClient(Decision fixed) {
    this.fixed = fixed == null ? Decision.DENY : fixed;
  }

  @Override
  public Decision decide(AuthorizationDecisionRequest request) {
    return fixed;
  }
}
