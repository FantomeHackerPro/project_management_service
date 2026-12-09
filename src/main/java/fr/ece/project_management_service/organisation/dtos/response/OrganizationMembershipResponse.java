package fr.ece.project_management_service.organisation.dtos.response;

import fr.ece.project_management_service.enums.MembershipStatus;
import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'une adhésion d'organisation (PMS-ORG-005). */
public record OrganizationMembershipResponse(
    UUID id,
    UUID organizationId,
    String userId,
    MembershipStatus status,
    Instant joinedAt,
    Instant createdAt,
    Instant updatedAt) {}
