package fr.ece.project_management_service.projet.mapper;

import fr.ece.project_management_service.projet.dtos.response.ProjectMembershipResponse;
import fr.ece.project_management_service.projet.entities.ProjectMembership;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de l'adhésion projet (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface ProjectMembershipMapper {

  ProjectMembershipResponse toResponse(ProjectMembership entity);
}
