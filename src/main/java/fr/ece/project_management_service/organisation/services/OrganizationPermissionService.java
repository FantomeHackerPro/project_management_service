package fr.ece.project_management_service.organisation.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationPermissionGrantRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationPermissionResponse;
import java.util.UUID;

/**
 * Contrat d'attribution des permissions Admin explicites (PMS-ORG-006).
 *
 * <p>Opérations <strong>Owner-only</strong> : aucun privilège n'est implicite et la délégation de
 * permission ne peut être exercée que par le Owner (CON-003).
 */
public interface OrganizationPermissionService {

  /** Attribue une permission explicite à un Admin (Owner-only). */
  OrganizationPermissionResponse grant(
      UUID organizationId, OrganizationPermissionGrantRequest request);

  /** Liste les permissions attribuées (Owner-only). */
  PageResponse<OrganizationPermissionResponse> list(
      UUID organizationId, Integer page, Integer size, String sort);

  /** Révoque une permission attribuée (Owner-only). */
  void revoke(UUID organizationId, UUID grantId);
}
