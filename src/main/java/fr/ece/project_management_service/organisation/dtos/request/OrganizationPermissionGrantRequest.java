package fr.ece.project_management_service.organisation.dtos.request;

import fr.ece.project_management_service.organisation.entities.OrganizationPermissionCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Attribution d'une permission explicite à un Admin (Owner-only — PMS-ORG-006). */
public record OrganizationPermissionGrantRequest(
    @NotBlank(message = "L'identifiant de l'administrateur est obligatoire.")
        @Size(max = 255, message = "L'identifiant de l'administrateur est trop long.")
        String adminUserId,
    @NotNull(message = "Le code de permission est obligatoire.")
        OrganizationPermissionCode permissionCode) {}
