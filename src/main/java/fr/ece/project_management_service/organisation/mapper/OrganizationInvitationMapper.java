package fr.ece.project_management_service.organisation.mapper;

import fr.ece.project_management_service.organisation.dtos.response.OrganizationInvitationResponse;
import fr.ece.project_management_service.organisation.entities.OrganizationInvitation;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de l'invitation. N'expose jamais l'empreinte de jeton. */
@Mapper(componentModel = "spring")
public interface OrganizationInvitationMapper {

  OrganizationInvitationResponse toResponse(OrganizationInvitation entity);
}
