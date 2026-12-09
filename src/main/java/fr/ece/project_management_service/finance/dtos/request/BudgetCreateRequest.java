package fr.ece.project_management_service.finance.dtos.request;

import fr.ece.project_management_service.enums.BudgetType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Création d'une enveloppe budgétaire (PMS-FIN-001).
 *
 * <p>Devise ISO 4217 (3 lettres) ; montant positif ; période facultative mais cohérente. La
 * précision et l'arrondi monétaires sont appliqués côté service ({@code MoneyRoundingPolicy},
 * OQ-008).
 */
public record BudgetCreateRequest(
    @NotNull(message = "Le type de budget est obligatoire.") BudgetType type,
    @NotBlank(message = "La devise est obligatoire.")
        @Pattern(
            regexp = "[A-Za-z]{3}",
            message = "La devise doit être un code ISO 4217 (3 lettres).")
        String currency,
    @NotNull(message = "Le montant est obligatoire.")
        @DecimalMin(value = "0.00", message = "Le montant ne peut être négatif.")
        BigDecimal amount,
    LocalDate periodStart,
    LocalDate periodEnd) {}
