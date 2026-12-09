package fr.ece.project_management_service.ressource.dtos.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/** Mise à jour d'une affectation (PMS-RES-002). L'activité ciblée n'est pas modifiable. */
public record ResourceAssignmentUpdateRequest(
    @NotNull(message = "Les unités de charge sont obligatoires.")
        @DecimalMin(
            value = "0.01",
            message = "Les unités de charge doivent être strictement positives.")
        BigDecimal units,
    Instant periodStart,
    Instant periodEnd,
    BigDecimal cost) {}
