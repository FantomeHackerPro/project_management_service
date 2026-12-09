package fr.ece.project_management_service.wbs.mapper;

import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.entities.WorkItem;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'un élément WBS (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface WorkItemMapper {

  WorkItemResponse toResponse(WorkItem entity);
}
