package fr.ece.project_management_service.ressource.dtos.response;

import java.time.Instant;
import java.util.UUID;

/** Représentation d'une exception de surcharge confirmée renvoyée par l'API. */
public record OverloadExceptionResponse(
    UUID id,
    UUID projectId,
    UUID resourceId,
    Instant periodStart,
    Instant periodEnd,
    String confirmedByUserId,
    String reason,
    Instant createdAt,
    Instant updatedAt) {}
