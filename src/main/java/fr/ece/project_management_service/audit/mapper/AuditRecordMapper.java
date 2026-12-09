package fr.ece.project_management_service.audit.mapper;

import fr.ece.project_management_service.audit.dtos.response.AuditRecordResponse;
import fr.ece.project_management_service.audit.entities.AuditRecord;
import org.mapstruct.Mapper;

/** Mapper entité → DTO de la piste d'audit (ARC-014). Aucune logique métier. */
@Mapper(componentModel = "spring")
public interface AuditRecordMapper {

  AuditRecordResponse toResponse(AuditRecord entity);
}
