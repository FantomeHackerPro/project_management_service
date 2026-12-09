package fr.ece.project_management_service.organisation.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMemberAddRequest;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationMembershipUpdateRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationMembershipResponse;
import java.util.UUID;

/** Contrat de gestion des adhésions d'organisation (PMS-ORG-005). */
public interface OrganizationMembershipService {

  /** Liste les adhésions de l'organisation. */
  PageResponse<OrganizationMembershipResponse> list(
      UUID organizationId, Integer page, Integer size, String sort);

  /** Ajoute (ou réactive) un membre dans l'organisation. */
  OrganizationMembershipResponse add(UUID organizationId, OrganizationMemberAddRequest request);

  /** Change le statut d'une adhésion (ajout/suspension/retrait). */
  OrganizationMembershipResponse updateStatus(
      UUID organizationId, UUID membershipId, OrganizationMembershipUpdateRequest request);

  /** Retire un membre de l'organisation (statut {@code REMOVED}, historique préservé). */
  void remove(UUID organizationId, UUID membershipId);
}
