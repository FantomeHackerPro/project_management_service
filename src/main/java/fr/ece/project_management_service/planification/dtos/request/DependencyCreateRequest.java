package fr.ece.project_management_service.planification.dtos.request;

import fr.ece.project_management_service.enums.DependencyType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Création d'une dépendance entre deux activités (PMS-PLAN-002). Le projet est fourni par le chemin
 * d'API ; l'acteur est l'acteur authentifié.
 */
public record DependencyCreateRequest(
    @NotNull(message = "Le prédécesseur est obligatoire.") UUID predecessorId,
    @NotNull(message = "Le successeur est obligatoire.") UUID successorId,
    @NotNull(message = "Le type de dépendance est obligatoire.") DependencyType type,
    BigDecimal lag) {}
