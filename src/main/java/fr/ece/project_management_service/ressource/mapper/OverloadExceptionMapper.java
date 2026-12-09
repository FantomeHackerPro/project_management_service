package fr.ece.project_management_service.ressource.mapper;

import fr.ece.project_management_service.ressource.dtos.response.OverloadExceptionResponse;
import fr.ece.project_management_service.ressource.entities.OverloadException;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une exception de surcharge (ARC-014). */
@Mapper(componentModel = "spring")
public interface OverloadExceptionMapper {

  OverloadExceptionResponse toResponse(OverloadException entity);
}
