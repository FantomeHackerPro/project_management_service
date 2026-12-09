package fr.ece.project_management_service.planification.mapper;

import fr.ece.project_management_service.planification.dtos.response.CalendarResponse;
import fr.ece.project_management_service.planification.entities.Calendar;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'un calendrier (ARC-014). */
@Mapper(componentModel = "spring")
public interface CalendarMapper {

  CalendarResponse toResponse(Calendar entity);
}
