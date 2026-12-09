package fr.ece.project_management_service.finance.dtos.response;

import fr.ece.project_management_service.enums.BudgetType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Représentation d'une enveloppe budgétaire renvoyée par l'API (jamais l'entité JPA — BP-003). */
public record BudgetResponse(
    UUID id,
    UUID projectId,
    BudgetType type,
    String currency,
    BigDecimal amount,
    LocalDate periodStart,
    LocalDate periodEnd,
    Instant createdAt,
    Instant updatedAt) {}
