package fr.ece.project_management_service.planification.dtos.response;

import fr.ece.project_management_service.enums.CalendarScope;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Représentation d'un calendrier renvoyée par l'API. */
public record CalendarResponse(
    UUID id,
    UUID projectId,
    CalendarScope scope,
    UUID scopeRefId,
    String timezone,
    Map<String, Object> workingRules,
    Instant createdAt,
    Instant updatedAt) {}
