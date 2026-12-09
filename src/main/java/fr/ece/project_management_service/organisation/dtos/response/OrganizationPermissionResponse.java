package fr.ece.project_management_service.organisation.dtos.response;

import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'une permission Admin explicite (PMS-ORG-006). */
public record OrganizationPermissionResponse(
    UUID id,
    UUID organizationId,
    String adminUserId,
    String permissionCode,
    String grantedByUserId,
    Instant createdAt) {}
