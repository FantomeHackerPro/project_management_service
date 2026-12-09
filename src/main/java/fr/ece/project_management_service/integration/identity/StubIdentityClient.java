package fr.ece.project_management_service.integration.identity;

/**
 * Implémentation <strong>stub documentée</strong> du client Identity (CON-008 / OQ-002).
 *
 * <p>Aucun appel réseau : renvoie un statut ASPEN fixe paramétré ({@code
 * app.integration.identity.stub-status}, {@code INACTIVE} par défaut). Ce stub est la valeur par
 * défaut tant que le contrat REST/JSON Identity ↔ PMS n'est pas validé (OQ-002).
 */
public class StubIdentityClient implements IdentityClient {

  private final AspenAccountStatus fixedStatus;

  public StubIdentityClient(AspenAccountStatus fixedStatus) {
    this.fixedStatus = fixedStatus == null ? AspenAccountStatus.UNKNOWN : fixedStatus;
  }

  @Override
  public IdentityProfile resolve(String userId) {
    return new IdentityProfile(userId, fixedStatus, null, null);
  }
}
