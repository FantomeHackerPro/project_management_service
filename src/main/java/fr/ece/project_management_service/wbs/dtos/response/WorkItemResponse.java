package fr.ece.project_management_service.wbs.dtos.response;

import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Représentation exposée d'un élément WBS (jamais l'entité JPA — BP-003). */
public record WorkItemResponse(
    UUID id,
    UUID projectId,
    UUID parentId,
    WorkItemType type,
    String name,
    String description,
    BigDecimal duration,
    Instant plannedStart,
    Instant plannedEnd,
    WorkItemStatus status,
    int sortOrder,
    Instant createdAt,
    Instant updatedAt) {}
