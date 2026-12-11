package fr.ece.project_management_service.integration.authorization.providers;

import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.integration.authorization.AuthorizationRequestFactory;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.integration.identity.IdentityClient;
import fr.ece.project_management_service.integration.identity.IdentityProfile;
import fr.ece.project_management_service.integration.security.ActorIdResolver;
import fr.ece.project_management_service.integration.security.SecurityServiceClient;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Implémentation de la chaîne d'autorisation des opérations métier protégées (KC-PM-004/005/007).
 *
 * <p>Un JWT valide n'est pas une autorisation métier (SEC-018). L'ordre des maillons est :
 *
 * <ol>
 *   <li><strong>Statut du compte ASPEN</strong> (Identity) — un statut {@link
 *       fr.ece.project_management_service.integration.identity.AspenAccountStatus#UNKNOWN}
 *       (indéterminé, indisponibilité) vaut non actif (SEC-023 / KC-PM-007).
 *   <li><strong>Décision du Security Service</strong> — seule une décision {@code ALLOW} poursuit
 *       (SEC-INT-F-006) ; {@code DENY} est un refus 403 (SEC-INT-F-007), et l'absence de décision
 *       exploitable un 503 contrôlé (SEC-INT-F-008).
 * </ol>
 *
 * <p>Le <strong>contrôle de périmètre</strong> local (Owner / membre actif / créateur) reste porté
 * par la garde d'autorisation du module concerné (KC-PM-009) : c'est le troisième maillon de la
 * chaîne, appliqué après ceux-ci.
 *
 * <p><strong>Fail closed</strong> : tout échec interrompt l'opération, sans divulguer la cause
 * exacte du refus.
 */
@Service
public class AuthorizationServiceProvider implements AuthorizationService {

  private final IdentityClient identityClient;
  private final ActorIdResolver actorIdResolver;
  private final AuthorizationRequestFactory requestFactory;
  private final SecurityServiceClient securityServiceClient;
  private final CurrentActor currentActor;

  public AuthorizationServiceProvider(
      IdentityClient identityClient,
      ActorIdResolver actorIdResolver,
      AuthorizationRequestFactory requestFactory,
      SecurityServiceClient securityServiceClient,
      CurrentActor currentActor) {
    this.identityClient = identityClient;
    this.actorIdResolver = actorIdResolver;
    this.requestFactory = requestFactory;
    this.securityServiceClient = securityServiceClient;
    this.currentActor = currentActor;
  }

  @Override
  public String requirePermission(
      String action,
      String resourceType,
      String resourceId,
      UUID organizationId,
      UUID projectId,
      Map<String, Object> attributes) {
    String subject = currentActor.userId();
    IdentityProfile profile = identityClient.resolve(subject);
    if (!profile.status().allowsAccess()) {
      throw new AccessDeniedException(
          "Compte ASPEN non actif ou statut indéterminé : opération refusée (SEC-023).");
    }
    // SEC-INT-F-004 : l'actorId est dérivé du sujet authentifié et de sa correspondance Identity
    // (jamais d'une valeur fournie par le frontend) ; cf. ActorIdResolver (OPEN-01).
    String actorId = actorIdResolver.resolve(subject, profile);
    // SEC-INT-F-005 : la ressource et la portée sont construites depuis les données du PMS.
    AuthorizationDecisionRequest request =
        requestFactory.create(
            actorId, action, resourceType, resourceId, organizationId, projectId, attributes);
    // SEC-INT-F-008 : une absence de décision exploitable lève AuthorizationUnavailableException
    // (503) ; l'opération protégée n'est alors jamais exécutée.
    Decision decision = securityServiceClient.decide(request);
    if (decision != Decision.ALLOW) {
      throw new AccessDeniedException("Décision Security refusée : opération refusée (SEC-019).");
    }
    return subject;
  }
}
