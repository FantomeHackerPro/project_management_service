package fr.ece.project_management_service.organisation.dtos.response;

import fr.ece.project_management_service.enums.OrganizationStatus;
import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'une organisation (jamais l'entité JPA — BP-003). */
public record OrganizationResponse(
    UUID id,
    String name,
    String description,
    OrganizationStatus status,
    String ownerUserId,
    Instant createdAt,
    Instant updatedAt) {}
