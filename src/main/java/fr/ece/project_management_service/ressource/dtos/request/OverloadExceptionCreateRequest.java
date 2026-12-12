package fr.ece.project_management_service.ressource.dtos.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/**
 * Confirmation d'une exception de surcharge.
 *
 * <p>L'acceptation est soumise à permission (défaut remplaçable : tout acteur ayant accès au
 * projet) et systématiquement auditée.
 */
public record OverloadExceptionCreateRequest(
    @NotNull(message = "La ressource concernée est obligatoire.") UUID resourceId,
    @NotNull(message = "Le début de période est obligatoire.") Instant periodStart,
    @NotNull(message = "La fin de période est obligatoire.") Instant periodEnd,
    String reason) {}
