package fr.ece.project_management_service.organisation.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Ajout direct d'un membre à une organisation (PMS-ORG-005). */
public record OrganizationMemberAddRequest(
    @NotBlank(message = "L'identifiant de l'utilisateur est obligatoire.")
        @Size(max = 255, message = "L'identifiant de l'utilisateur est trop long.")
        String userId) {}
