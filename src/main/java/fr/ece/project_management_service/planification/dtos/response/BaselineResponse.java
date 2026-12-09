package fr.ece.project_management_service.planification.dtos.response;

import fr.ece.project_management_service.enums.BaselineStatus;
import java.time.Instant;
import java.util.UUID;

/** Représentation d'une baseline renvoyée par l'API. */
public record BaselineResponse(
    UUID id,
    UUID projectId,
    String versionLabel,
    Instant referenceDate,
    String authorUserId,
    BaselineStatus status,
    long itemCount,
    Instant createdAt,
    Instant updatedAt) {}
