package fr.ece.project_management_service.finance.dtos.request;

import fr.ece.project_management_service.enums.CostCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Enregistrement d'un coût planifié ou réalisé (PMS-FIN-002/003).
 *
 * <p>Le coût peut cibler une activité ({@code workItemId}) et/ou une ressource ({@code resourceId})
 * du même projet ; ces références sont facultatives.
 */
public record CostRecordCreateRequest(
    UUID workItemId,
    UUID resourceId,
    @NotNull(message = "La catégorie de coût est obligatoire.") CostCategory category,
    @NotNull(message = "Le montant est obligatoire.")
        @DecimalMin(value = "0.00", message = "Le montant ne peut être négatif.")
        BigDecimal amount,
    @NotNull(message = "Le caractère planifié/réalisé est obligatoire.") Boolean planned,
    @NotNull(message = "La date d'enregistrement est obligatoire.") LocalDate recordDate,
    @NotBlank(message = "La devise est obligatoire.")
        @Pattern(
            regexp = "[A-Za-z]{3}",
            message = "La devise doit être un code ISO 4217 (3 lettres).")
        String currency,
    @Size(max = 64, message = "La provenance ne peut dépasser 64 caractères.") String source) {}
