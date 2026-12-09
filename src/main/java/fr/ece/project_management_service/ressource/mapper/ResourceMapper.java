package fr.ece.project_management_service.ressource.mapper;

import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une ressource (ARC-014). */
@Mapper(componentModel = "spring")
public interface ResourceMapper {

  ResourceResponse toResponse(Resource entity);
}
