package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.ResourceCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import java.util.UUID;

/** Contrat de gestion des ressources de projet (PMS-RES-001/003). */
public interface ResourceService {

  /** Crée une ressource dans le périmètre d'un projet (PMS-RES-001). */
  ResourceResponse create(UUID projectId, ResourceCreateRequest request);

  /** Consulte une ressource d'un projet (PMS-RES-001). */
  ResourceResponse get(UUID projectId, UUID resourceId);

  /** Liste les ressources d'un projet (PMS-RES-001). */
  PageResponse<ResourceResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie une ressource (capacité, disponibilité, coût, calendrier — PMS-RES-001/003). */
  ResourceResponse update(UUID projectId, UUID resourceId, ResourceUpdateRequest request);

  /** Supprime logiquement une ressource (BP-027). */
  void delete(UUID projectId, UUID resourceId);
}
