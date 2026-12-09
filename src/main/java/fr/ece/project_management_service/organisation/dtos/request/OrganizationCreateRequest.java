package fr.ece.project_management_service.organisation.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création d'une organisation (PMS-ORG-001). L'Owner est l'acteur authentifié (jamais fourni). */
public record OrganizationCreateRequest(
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @Size(max = 10000, message = "La description est trop longue.") String description) {}
