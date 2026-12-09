package fr.ece.project_management_service.integration.security;

/**
 * Implémentation <strong>stub documentée</strong> du client Security (CON-008 / OQ-002).
 *
 * <p>Elle n'effectue aucun appel réseau et renvoie une décision fixe paramétrée ({@code
 * app.integration.security.stub-decision}, {@code DENY} par défaut). Ce stub est la valeur par
 * défaut tant que le contrat REST/JSON Security ↔ PMS n'est pas validé : il ne doit pas être
 * considéré comme un contrat validé et doit céder la place à {@link RestSecurityDecisionClient} dès
 * validation.
 */
public class StubSecurityDecisionClient implements SecurityDecisionClient {

  private final SecurityDecision fixed;

  public StubSecurityDecisionClient(SecurityDecision fixed) {
    this.fixed = fixed == null ? SecurityDecision.DENY : fixed;
  }

  @Override
  public SecurityDecision decide(SecurityDecisionRequest request) {
    return fixed;
  }
}
