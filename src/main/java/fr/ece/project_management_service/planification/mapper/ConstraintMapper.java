package fr.ece.project_management_service.planification.mapper;

import fr.ece.project_management_service.planification.dtos.response.ConstraintResponse;
import fr.ece.project_management_service.planification.entities.Constraint;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une contrainte de dates (ARC-014). */
@Mapper(componentModel = "spring")
public interface ConstraintMapper {

  ConstraintResponse toResponse(Constraint entity);
}
