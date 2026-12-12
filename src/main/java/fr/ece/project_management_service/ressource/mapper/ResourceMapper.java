package fr.ece.project_management_service.ressource.mapper;

import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une ressource. */
@Mapper(componentModel = "spring")
public interface ResourceMapper {

  ResourceResponse toResponse(Resource entity);
}
