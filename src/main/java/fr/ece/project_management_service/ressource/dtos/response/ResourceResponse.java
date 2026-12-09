package fr.ece.project_management_service.ressource.dtos.response;

import fr.ece.project_management_service.enums.ResourceType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Représentation d'une ressource renvoyée par l'API (jamais l'entité JPA — BP-003). */
public record ResourceResponse(
    UUID id,
    UUID projectId,
    ResourceType type,
    String name,
    BigDecimal capacity,
    Map<String, Object> availability,
    BigDecimal cost,
    UUID calendarId,
    Instant createdAt,
    Instant updatedAt) {}
