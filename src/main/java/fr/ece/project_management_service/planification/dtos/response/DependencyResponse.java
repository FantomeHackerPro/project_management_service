package fr.ece.project_management_service.planification.dtos.response;

import fr.ece.project_management_service.enums.DependencyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Représentation d'une dépendance renvoyée par l'API. */
public record DependencyResponse(
    UUID id,
    UUID projectId,
    UUID predecessorId,
    UUID successorId,
    DependencyType type,
    BigDecimal lag,
    Instant createdAt,
    Instant updatedAt) {}
