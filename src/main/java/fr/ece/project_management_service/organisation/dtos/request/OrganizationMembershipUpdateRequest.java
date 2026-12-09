package fr.ece.project_management_service.organisation.dtos.request;

import fr.ece.project_management_service.enums.MembershipStatus;
import jakarta.validation.constraints.NotNull;

/** Changement de statut d'une adhésion (ajout/suspension/retrait — PMS-ORG-005). */
public record OrganizationMembershipUpdateRequest(
    @NotNull(message = "Le statut est obligatoire.") MembershipStatus status) {}
