package fr.ece.project_management_service.planification.dtos.request;

import fr.ece.project_management_service.enums.ConstraintType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Création d'une contrainte de dates (PMS-PLAN-006). */
public record ConstraintCreateRequest(
    @NotNull(message = "L'activité concernée est obligatoire.") UUID workItemId,
    @NotNull(message = "Le type de contrainte est obligatoire.") ConstraintType type,
    @NotNull(message = "La date de contrainte est obligatoire.") Instant constraintDate,
    Map<String, Object> parameters) {}
