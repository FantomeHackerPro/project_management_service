package fr.ece.project_management_service.planification.dtos.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Résultat d'un recalcul de planification (PMS-PLAN-007/009).
 *
 * <p>Renvoie le nombre d'activités dont les dates ont été modifiées, le <strong>chemin
 * critique</strong> recalculé (identifiants d'éléments WBS) et d'éventuels avertissements
 * (contraintes « au plus tard » non satisfaites).
 */
public record SchedulingResultResponse(
    UUID projectId,
    Instant calculatedAt,
    int updatedActivities,
    List<UUID> criticalPath,
    List<String> warnings) {}
