package fr.ece.project_management_service.projet.dtos.request;

import fr.ece.project_management_service.enums.MembershipStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mise à jour du rôle / statut d'une adhésion projet (PMS-PRJ-006). */
public record ProjectMembershipUpdateRequest(
    @Size(max = 64, message = "Le rôle est trop long.") String role,
    @NotNull(message = "Le statut est obligatoire.") MembershipStatus status) {}
