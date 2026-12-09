package fr.ece.project_management_service.organisation.mapper;

import fr.ece.project_management_service.organisation.dtos.response.OrganizationResponse;
import fr.ece.project_management_service.organisation.entities.Organization;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de l'organisation (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface OrganizationMapper {

  OrganizationResponse toResponse(Organization entity);
}
