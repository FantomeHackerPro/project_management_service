package fr.ece.project_management_service.planification.mapper;

import fr.ece.project_management_service.planification.dtos.response.DependencyResponse;
import fr.ece.project_management_service.planification.entities.Dependency;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une dépendance (ARC-014). */
@Mapper(componentModel = "spring")
public interface DependencyMapper {

  DependencyResponse toResponse(Dependency entity);
}
