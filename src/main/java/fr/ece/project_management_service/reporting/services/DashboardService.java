package fr.ece.project_management_service.reporting.services;

import fr.ece.project_management_service.reporting.dtos.response.ProjectDashboardResponse;
import java.util.UUID;

/**
 * Contrat des indicateurs de synthèse de projet (PMS-REP-001).
 *
 * <p>Lecture seule ; les indicateurs respectent le périmètre d'accès du projet.
 */
public interface DashboardService {

  /** Indicateurs de synthèse d'un projet accessible par l'acteur (PMS-REP-001). */
  ProjectDashboardResponse projectDashboard(UUID projectId);
}
