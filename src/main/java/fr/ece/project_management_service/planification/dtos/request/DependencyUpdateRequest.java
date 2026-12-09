package fr.ece.project_management_service.planification.dtos.request;

import fr.ece.project_management_service.enums.DependencyType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Mise à jour d'une dépendance (PMS-PLAN-002). Les extrémités sont immuables : modifier le graphe
 * passe par la suppression puis la recréation de la dépendance.
 */
public record DependencyUpdateRequest(
    @NotNull(message = "Le type de dépendance est obligatoire.") DependencyType type,
    BigDecimal lag) {}
