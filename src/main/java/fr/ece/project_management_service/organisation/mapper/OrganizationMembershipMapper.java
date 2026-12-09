package fr.ece.project_management_service.organisation.mapper;

import fr.ece.project_management_service.organisation.dtos.response.OrganizationMembershipResponse;
import fr.ece.project_management_service.organisation.entities.OrganizationMembership;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de l'adhésion (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface OrganizationMembershipMapper {

  OrganizationMembershipResponse toResponse(OrganizationMembership entity);
}
