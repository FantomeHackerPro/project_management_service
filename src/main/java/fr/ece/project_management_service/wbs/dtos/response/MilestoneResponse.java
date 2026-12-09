package fr.ece.project_management_service.wbs.dtos.response;

import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'un jalon (jamais l'entité JPA — BP-003). */
public record MilestoneResponse(
    UUID id,
    UUID projectId,
    UUID workItemId,
    String name,
    Instant date,
    Instant createdAt,
    Instant updatedAt) {}
