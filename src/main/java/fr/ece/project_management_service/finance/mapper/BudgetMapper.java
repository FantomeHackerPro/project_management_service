package fr.ece.project_management_service.finance.mapper;

import fr.ece.project_management_service.finance.dtos.response.BudgetResponse;
import fr.ece.project_management_service.finance.entities.Budget;
import org.mapstruct.Mapper;

/** Mapper entité → DTO d'une enveloppe budgétaire (ARC-014). */
@Mapper(componentModel = "spring")
public interface BudgetMapper {

  BudgetResponse toResponse(Budget entity);
}
