package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceAssignmentUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceAssignmentResponse;
import java.util.UUID;

/** Contrat de gestion des affectations ressource ↔ activité (PMS-RES-002). */
public interface ResourceAssignmentService {

  /** Affecte une ressource à une activité du projet (PMS-RES-002). */
  ResourceAssignmentResponse create(
      UUID projectId, UUID resourceId, ResourceAssignmentCreateRequest request);

  /** Consulte une affectation d'une ressource (PMS-RES-002). */
  ResourceAssignmentResponse get(UUID projectId, UUID resourceId, UUID assignmentId);

  /** Liste les affectations d'une ressource (PMS-RES-002). */
  PageResponse<ResourceAssignmentResponse> list(
      UUID projectId, UUID resourceId, Integer page, Integer size, String sort);

  /** Modifie les unités/période/coût d'une affectation (PMS-RES-002). */
  ResourceAssignmentResponse update(
      UUID projectId, UUID resourceId, UUID assignmentId, ResourceAssignmentUpdateRequest request);

  /** Retire une affectation (suppression logique — BP-027). */
  void delete(UUID projectId, UUID resourceId, UUID assignmentId);
}
