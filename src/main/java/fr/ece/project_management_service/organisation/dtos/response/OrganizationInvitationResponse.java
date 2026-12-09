package fr.ece.project_management_service.organisation.dtos.response;

import fr.ece.project_management_service.enums.InvitationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Représentation exposée d'une invitation (PMS-ORG-003/004).
 *
 * <p>Aucun jeton d'invitation (ni clair ni empreinte) n'est exposé : seule l'empreinte est
 * persistée et reste interne (SEC-014).
 */
public record OrganizationInvitationResponse(
    UUID id,
    UUID organizationId,
    String inviteeUserId,
    String inviteeEmail,
    String invitedByUserId,
    InvitationStatus status,
    Instant expiresAt,
    Instant createdAt) {}
