package fr.ece.project_management_service.execution.mapper;

import fr.ece.project_management_service.execution.dtos.response.ExecutionUpdateResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une mise à jour d'exécution (ARC-014). */
@Mapper(componentModel = "spring")
public interface ExecutionUpdateMapper {

  ExecutionUpdateResponse toResponse(ExecutionUpdate entity);
}
