package fr.ece.project_management_service.organisation.mapper;

import fr.ece.project_management_service.organisation.dtos.response.OrganizationPermissionResponse;
import fr.ece.project_management_service.organisation.entities.OrganizationPermissionGrant;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de la permission Admin (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface OrganizationPermissionMapper {

  OrganizationPermissionResponse toResponse(OrganizationPermissionGrant entity);
}
