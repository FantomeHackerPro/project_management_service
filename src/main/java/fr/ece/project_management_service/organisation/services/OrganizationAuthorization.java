package fr.ece.project_management_service.organisation.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.organisation.entities.Organization;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import fr.ece.project_management_service.organisation.repository.OrganizationMembershipRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationPermissionGrantRepository;
import fr.ece.project_management_service.organisation.repository.OrganizationRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code organisation} (SEC-016/017, CON-003).
 *
 * <p>Elle centralise les contrôles d'accès aux ressources d'une organisation : existence (404),
 * visibilité (Owner ou membre actif), opération réservée à l'Owner, et opération autorisée à
 * l'Owner <em>ou</em> à un Admin disposant d'une permission explicite. Tout refus lève {@link
 * AccessDeniedException} (fail closed → 403), ce qui empêche toute fuite d'information (404 plutôt
 * que 403 pour l'existence, 403 pour la visibilité/auteurisation).
 *
 * <p>Depuis le câblage de la chaîne d'autorisation (KC-PM-005/007), les opérations protégées
 * commencent par {@link #requireAuthorized} qui vérifie le statut du compte ASPEN (Identity) puis
 * la décision du Security Service ({@code AuthorizationService}). Le périmètre local décrit
 * ci-dessus constitue le <strong>troisième maillon</strong>, appliqué ensuite.
 *
 * <p><strong>OQ-001</strong> : la matrice exacte des permissions et des opérations Owner-only est
 * un point ouvert ; ces contrôles locaux restent un défaut remplaçable par la décision du Security
 * Service.
 */
@Component
public class OrganizationAuthorization {

  private final OrganizationRepository organizationRepository;
  private final OrganizationMembershipRepository membershipRepository;
  private final OrganizationPermissionGrantRepository permissionGrantRepository;
  private final CurrentActor currentActor;
  private final AuthorizationService authorizationService;

  public OrganizationAuthorization(
      OrganizationRepository organizationRepository,
      OrganizationMembershipRepository membershipRepository,
      OrganizationPermissionGrantRepository permissionGrantRepository,
      CurrentActor currentActor,
      AuthorizationService authorizationService) {
    this.organizationRepository = organizationRepository;
    this.membershipRepository = membershipRepository;
    this.permissionGrantRepository = permissionGrantRepository;
    this.currentActor = currentActor;
    this.authorizationService = authorizationService;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /**
   * Maillons 1 et 2 de la chaîne d'autorisation (statut du compte ASPEN puis décision Security —
   * KC-PM-005/007) pour une opération du module {@code organisation}.
   *
   * <p>Le maillon 3 (périmètre local) est porté par {@link #requireViewable}, {@link #requireOwner}
   * et {@link #requireOwnerOrPermission}, appliqués <strong>après</strong> cet appel.
   *
   * @param action action soumise à autorisation (par ex. {@code organization.create})
   * @param resourceType type de ressource visée (par ex. {@code ORGANIZATION})
   * @param resourceId identifiant de la ressource visée (peut être {@code null})
   * @param organizationId contexte organisation (peut être {@code null})
   */
  public void requireAuthorized(
      String action, String resourceType, String resourceId, UUID organizationId) {
    authorizationService.requirePermission(
        action, resourceType, resourceId, organizationId, null, Map.of());
  }

  /** Charge une organisation non supprimée ou lève 404 (sans révéler son existence à un tiers). */
  public Organization requireOrganization(UUID organizationId) {
    return organizationRepository
        .findByIdAndDeletedAtIsNull(organizationId)
        .orElseThrow(() -> new ResourceNotFoundException("Organisation introuvable."));
  }

  /** L'utilisateur est-il le Owner de l'organisation ? */
  public boolean isOwner(Organization organization, String userId) {
    return organization.getOwnerUserId().equals(userId);
  }

  /** L'utilisateur dispose-t-il d'une adhésion active ? */
  public boolean isActiveMember(UUID organizationId, String userId) {
    return membershipRepository.existsByOrganizationIdAndUserIdAndStatus(
        organizationId, userId, MembershipStatus.ACTIVE);
  }

  /** Exige que l'acteur puisse consulter l'organisation (Owner ou membre actif). */
  public void requireViewable(Organization organization, String userId) {
    if (!isOwner(organization, userId) && !isActiveMember(organization.getId(), userId)) {
      throw new AccessDeniedException("Accès refusé à cette organisation.");
    }
  }

  /** Exige que l'acteur soit le Owner (opération non délégable — CON-003). */
  public void requireOwner(Organization organization, String userId) {
    if (!isOwner(organization, userId)) {
      throw new AccessDeniedException("Opération réservée au propriétaire de l'organisation.");
    }
  }

  /** Exige que l'acteur soit le Owner ou un Admin disposant de la permission explicite. */
  public void requireOwnerOrPermission(
      Organization organization, String userId, OrganizationPermissionCode permission) {
    if (isOwner(organization, userId)) {
      return;
    }
    boolean granted =
        permissionGrantRepository.existsByOrganizationIdAndAdminUserIdAndPermissionCode(
            organization.getId(), userId, permission.name());
    if (!granted) {
      throw new AccessDeniedException("Permission insuffisante sur cette organisation.");
    }
  }
}
