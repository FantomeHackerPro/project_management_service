package fr.ece.project_management_service.projet.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Ajout d'un membre à un projet (PMS-PRJ-006). */
public record ProjectMemberAddRequest(
    @NotBlank(message = "L'identifiant de l'utilisateur est obligatoire.")
        @Size(max = 255, message = "L'identifiant de l'utilisateur est trop long.")
        String userId,
    @Size(max = 64, message = "Le rôle est trop long.") String role) {}
