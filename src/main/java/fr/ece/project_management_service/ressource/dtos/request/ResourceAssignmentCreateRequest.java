package fr.ece.project_management_service.ressource.dtos.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Affectation d'une ressource à une activité (PMS-RES-002). */
public record ResourceAssignmentCreateRequest(
    @NotNull(message = "L'activité affectée est obligatoire.") UUID workItemId,
    @NotNull(message = "Les unités de charge sont obligatoires.")
        @DecimalMin(
            value = "0.01",
            message = "Les unités de charge doivent être strictement positives.")
        BigDecimal units,
    Instant periodStart,
    Instant periodEnd,
    BigDecimal cost) {}
