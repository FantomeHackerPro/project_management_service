package fr.ece.project_management_service.wbs.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Modification d'un jalon (PMS-WBS-003). */
public record MilestoneUpdateRequest(
    UUID workItemId,
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @NotNull(message = "La date du jalon est obligatoire.") Instant date) {}
