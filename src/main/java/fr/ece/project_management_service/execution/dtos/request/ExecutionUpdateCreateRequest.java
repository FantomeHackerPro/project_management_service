package fr.ece.project_management_service.execution.dtos.request;

import fr.ece.project_management_service.enums.ExecutionStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Enregistrement d'une mise à jour d'avancement / exécution (PMS-EXEC-001/002).
 *
 * <p>La progression est bornée à 0..100. Les dates réelles sont facultatives et <strong>distinctes
 * </strong> des dates planifiées (CON-004). La validité de la transition de statut est vérifiée
 * côté service (machine à états, PMS-EXEC-001).
 */
public record ExecutionUpdateCreateRequest(
    @NotNull(message = "L'activité est obligatoire.") UUID workItemId,
    @NotNull(message = "La progression est obligatoire.")
        @DecimalMin(value = "0.00", message = "La progression ne peut être négative.")
        @DecimalMax(value = "100.00", message = "La progression ne peut dépasser 100.")
        BigDecimal progress,
    @NotNull(message = "Le statut d'exécution est obligatoire.") ExecutionStatus status,
    Instant actualStart,
    Instant actualEnd) {}
