package fr.ece.project_management_service.finance.mapper;

import fr.ece.project_management_service.finance.dtos.response.CostRecordResponse;
import fr.ece.project_management_service.finance.entities.CostRecord;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'un coût (ARC-014). */
@Mapper(componentModel = "spring")
public interface CostRecordMapper {

  CostRecordResponse toResponse(CostRecord entity);
}
