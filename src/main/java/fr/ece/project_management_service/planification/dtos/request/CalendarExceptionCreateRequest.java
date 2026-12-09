package fr.ece.project_management_service.planification.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Création d'une exception de calendrier (PMS-PLAN-005). */
public record CalendarExceptionCreateRequest(
    @NotNull(message = "Le début de la période est obligatoire.") Instant periodStart,
    @NotNull(message = "La fin de la période est obligatoire.") Instant periodEnd,
    @NotBlank(message = "Le type d'exception est obligatoire.")
        @Size(max = 32, message = "Le type d'exception est trop long.")
        String type) {}
