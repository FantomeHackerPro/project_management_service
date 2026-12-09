package fr.ece.project_management_service.planification.dtos.response;

import fr.ece.project_management_service.enums.ConstraintType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Représentation d'une contrainte de dates renvoyée par l'API. */
public record ConstraintResponse(
    UUID id,
    UUID projectId,
    UUID workItemId,
    ConstraintType type,
    Instant constraintDate,
    Map<String, Object> parameters,
    Instant createdAt,
    Instant updatedAt) {}
