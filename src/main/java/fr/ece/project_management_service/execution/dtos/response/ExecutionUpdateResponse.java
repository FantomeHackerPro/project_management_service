package fr.ece.project_management_service.execution.dtos.response;

import fr.ece.project_management_service.enums.ExecutionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'une mise à jour d'exécution (jamais l'entité JPA — BP-003). */
public record ExecutionUpdateResponse(
    UUID id,
    UUID workItemId,
    BigDecimal progress,
    ExecutionStatus status,
    Instant actualStart,
    Instant actualEnd,
    String authorUserId,
    Instant createdAt) {}
