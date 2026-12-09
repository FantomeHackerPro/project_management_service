package fr.ece.project_management_service.planification.mapper;

import fr.ece.project_management_service.planification.dtos.response.CalendarExceptionResponse;
import fr.ece.project_management_service.planification.entities.CalendarException;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une exception de calendrier (ARC-014). */
@Mapper(componentModel = "spring")
public interface CalendarExceptionMapper {

  CalendarExceptionResponse toResponse(CalendarException entity);
}
