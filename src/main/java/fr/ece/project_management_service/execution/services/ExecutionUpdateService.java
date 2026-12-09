package fr.ece.project_management_service.execution.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.execution.dtos.request.ExecutionUpdateCreateRequest;
import fr.ece.project_management_service.execution.dtos.response.ExecutionUpdateResponse;
import java.util.UUID;

/**
 * Contrat de suivi d'exécution (PMS-EXEC-001/002/004).
 *
 * <p>Également <strong>contrat inter-modules</strong> : le module {@code reporting} s'y réfère pour
 * lire l'historique d'exécution sans accéder au repository (ARC-012).
 */
public interface ExecutionUpdateService {

  /** Enregistre une mise à jour d'avancement/exécution (transition de statut contrôlée). */
  ExecutionUpdateResponse create(UUID projectId, ExecutionUpdateCreateRequest request);

  /**
   * Liste l'historique des mises à jour d'exécution d'un projet (PMS-EXEC-004).
   *
   * @param workItemId filtre facultatif sur une activité (doit appartenir au projet)
   */
  PageResponse<ExecutionUpdateResponse> list(
      UUID projectId, UUID workItemId, Integer page, Integer size, String sort);
}
