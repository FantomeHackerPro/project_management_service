package fr.ece.project_management_service.projet.dtos.request;

import fr.ece.project_management_service.enums.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Mise à jour des métadonnées d'un projet (PMS-PRJ-003). */
public record ProjectUpdateRequest(
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @Size(max = 10000, message = "La description est trop longue.") String description,
    @NotNull(message = "Le statut est obligatoire.") ProjectStatus status,
    LocalDate startDate,
    LocalDate endDate) {}
