package fr.ece.project_management_service.organisation.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.organisation.dtos.request.OrganizationInvitationRequest;
import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import java.util.UUID;

/** Contrat de gestion des invitations d'organisation (PMS-ORG-003/004). */
public interface OrganizationInvitationService {

  /** Invite un utilisateur à rejoindre l'organisation (état, échéance, trace — PMS-ORG-003). */
  OrganizationInvitationResponse invite(UUID organizationId, OrganizationInvitationRequest request);

  /** Liste les invitations de l'organisation. */
  PageResponse<OrganizationInvitationResponse> list(
      UUID organizationId, Integer page, Integer size, String sort);

  /** Accepte une invitation ; crée l'adhésion correspondante (PMS-ORG-004). */
  OrganizationInvitationResponse accept(UUID organizationId, UUID invitationId);

  /** Refuse une invitation ; aucune adhésion n'est créée (PMS-ORG-004). */
  OrganizationInvitationResponse decline(UUID organizationId, UUID invitationId);
}
