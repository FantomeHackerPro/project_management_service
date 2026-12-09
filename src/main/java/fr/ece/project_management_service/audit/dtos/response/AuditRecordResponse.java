package fr.ece.project_management_service.audit.dtos.response;

import fr.ece.project_management_service.enums.AuditAction;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Représentation exposée d'une entrée d'audit (jamais l'entité JPA — BP-003). */
public record AuditRecordResponse(
    UUID id,
    String actorUserId,
    AuditAction action,
    String resourceType,
    String resourceId,
    UUID organizationId,
    UUID projectId,
    String correlationId,
    Map<String, Object> changeSummary,
    Instant occurredAt) {}
