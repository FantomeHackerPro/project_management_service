package fr.ece.project_management_service.projet.mapper;

import fr.ece.project_management_service.projet.dtos.response.ProjectResponse;
import fr.ece.project_management_service.projet.entities.Project;
import org.mapstruct.Mapper;

/** Mapper entité → DTO du projet (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface ProjectMapper {

  ProjectResponse toResponse(Project entity);
}
