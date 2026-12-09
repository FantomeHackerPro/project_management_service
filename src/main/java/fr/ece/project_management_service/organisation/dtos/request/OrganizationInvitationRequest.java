package fr.ece.project_management_service.organisation.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Invitation d'un utilisateur à rejoindre une organisation (PMS-ORG-003). */
public record OrganizationInvitationRequest(
    @NotBlank(message = "L'identifiant de l'invité est obligatoire.")
        @Size(max = 255, message = "L'identifiant de l'invité est trop long.")
        String inviteeUserId,
    @Email(message = "L'adresse électronique est invalide.")
        @Size(max = 320, message = "L'adresse électronique est trop longue.")
        String inviteeEmail) {}
