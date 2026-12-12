package fr.ece.project_management_service.ressource.mapper;

import fr.ece.project_management_service.ressource.dtos.response.ResourceAssignmentResponse;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une affectation de ressource. */
@Mapper(componentModel = "spring")
public interface ResourceAssignmentMapper {

  ResourceAssignmentResponse toResponse(ResourceAssignment entity);
}
