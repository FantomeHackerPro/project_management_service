package fr.ece.project_management_service.planification.mapper;

import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import fr.ece.project_management_service.planification.entities.Baseline;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une baseline (ARC-014) ; le nombre d'items est fourni à part. */
@Mapper(componentModel = "spring")
public interface BaselineMapper {

  BaselineResponse toResponse(Baseline entity, long itemCount);
}
