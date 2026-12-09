package fr.ece.project_management_service.organisation.dtos.request;

import fr.ece.project_management_service.enums.OrganizationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mise à jour complète d'une organisation (PMS-ORG-002). Le Owner n'est jamais modifiable. */
public record OrganizationUpdateRequest(
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @Size(max = 10000, message = "La description est trop longue.") String description,
    @NotNull(message = "Le statut est obligatoire.") OrganizationStatus status) {}
