package fr.ece.project_management_service.ressource.dtos.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Représentation d'une affectation ressource ↔ activité renvoyée par l'API. */
public record ResourceAssignmentResponse(
    UUID id,
    UUID resourceId,
    UUID workItemId,
    BigDecimal units,
    Instant periodStart,
    Instant periodEnd,
    BigDecimal cost,
    Instant createdAt,
    Instant updatedAt) {}
