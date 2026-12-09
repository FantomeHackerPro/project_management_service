package fr.ece.project_management_service.planification.dtos.response;

import java.time.Instant;
import java.util.UUID;

/** Représentation d'une exception de calendrier renvoyée par l'API. */
public record CalendarExceptionResponse(
    UUID id,
    UUID calendarId,
    Instant periodStart,
    Instant periodEnd,
    String type,
    Instant createdAt,
    Instant updatedAt) {}
