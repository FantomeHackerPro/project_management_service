package fr.ece.project_management_service.projet.dtos.response;

import fr.ece.project_management_service.enums.MembershipStatus;
import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'une adhésion projet (PMS-PRJ-006). */
public record ProjectMembershipResponse(
    UUID id,
    UUID projectId,
    String userId,
    String role,
    MembershipStatus status,
    Instant createdAt,
    Instant updatedAt) {}
