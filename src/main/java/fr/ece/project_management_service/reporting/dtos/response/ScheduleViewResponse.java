package fr.ece.project_management_service.reporting.dtos.response;

import java.util.List;
import java.util.UUID;

/**
 * Vue de suivi planifié/réel d'un projet (PMS-REP-002/003).
 *
 * <p>Les filtres appliqués (statut, type) ne font que <strong>réduire</strong> un jeu de données
 * déjà restreint au périmètre d'accès du projet : ils ne peuvent pas contourner les autorisations
 * (PMS-REP-003).
 *
 * @param projectId projet concerné
 * @param totalRows nombre de lignes après filtrage
 * @param rows lignes de la vue
 */
public record ScheduleViewResponse(UUID projectId, int totalRows, List<ScheduleViewRow> rows) {}
