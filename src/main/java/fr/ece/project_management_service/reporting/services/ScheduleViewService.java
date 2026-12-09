package fr.ece.project_management_service.reporting.services;

import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.reporting.dtos.response.ScheduleViewResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat des vues de planification et de suivi (PMS-REP-002/003).
 *
 * <p>Expose des données exploitables par le frontend, filtrables par critères métier sans jamais
 * contourner les autorisations (les filtres ne s'appliquent qu'à l'intérieur du périmètre du projet
 * autorisé).
 */
public interface ScheduleViewService {

  /**
   * Vue de suivi planifié/réel des activités d'un projet (PMS-REP-002), filtrable par statut WBS
   * et/ou type d'élément (PMS-REP-003).
   */
  ScheduleViewResponse scheduleView(UUID projectId, WorkItemStatus status, WorkItemType type);

  /** Vue d'avancement (progression effective par activité) d'un projet (PMS-REP-002). */
  List<ProgressResponse> progressView(UUID projectId);
}
