package fr.ece.project_management_service.organisation.mapper;

import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import fr.ece.project_management_service.organisation.entities.OrganizationInvitation;
import org.mapstruct.Mapper;

/**
 * Mapper entité → DTO de l'invitation (ARC-014). N'expose jamais l'empreinte de jeton (SEC-014).
 */
@Mapper(componentModel = "spring")
public interface OrganizationInvitationMapper {

  OrganizationInvitationResponse toResponse(OrganizationInvitation entity);
}
