package fr.ece.project_management_service.finance.dtos.response;

import fr.ece.project_management_service.enums.CostCategory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Représentation d'un coût renvoyée par l'API (jamais l'entité JPA — BP-003). */
public record CostRecordResponse(
    UUID id,
    UUID projectId,
    UUID workItemId,
    UUID resourceId,
    CostCategory category,
    BigDecimal amount,
    boolean planned,
    LocalDate recordDate,
    String currency,
    String source,
    Instant createdAt,
    Instant updatedAt) {}
