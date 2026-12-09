package fr.ece.project_management_service.projet.dtos.response;

import fr.ece.project_management_service.enums.ProjectStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Représentation exposée d'un projet (jamais l'entité JPA — BP-003). */
public record ProjectResponse(
    UUID id,
    UUID organizationId,
    String creatorUserId,
    String name,
    String description,
    ProjectStatus status,
    LocalDate startDate,
    LocalDate endDate,
    Instant createdAt,
    Instant updatedAt) {}
