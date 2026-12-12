package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.ConstraintCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.ConstraintUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.ConstraintResponse;
import java.util.UUID;

/** Contrat de gestion des contraintes de dates pesant sur les activités. */
public interface ConstraintService {

  /** Crée une contrainte sur une activité d'un projet. */
  ConstraintResponse create(UUID projectId, ConstraintCreateRequest request);

  /** Consulte une contrainte d'un projet. */
  ConstraintResponse get(UUID projectId, UUID constraintId);

  /** Liste les contraintes d'un projet. */
  PageResponse<ConstraintResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie une contrainte. */
  ConstraintResponse update(UUID projectId, UUID constraintId, ConstraintUpdateRequest request);

  /** Supprime logiquement une contrainte. */
  void delete(UUID projectId, UUID constraintId);
}
