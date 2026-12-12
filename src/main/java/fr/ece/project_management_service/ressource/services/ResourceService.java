package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.ResourceCreateRequest;
import fr.ece.project_management_service.ressource.dtos.request.ResourceUpdateRequest;
import fr.ece.project_management_service.ressource.dtos.response.ResourceResponse;
import java.util.UUID;

/** Contrat de gestion des ressources de projet. */
public interface ResourceService {

  /** Crée une ressource dans le périmètre d'un projet. */
  ResourceResponse create(UUID projectId, ResourceCreateRequest request);

  /** Consulte une ressource d'un projet. */
  ResourceResponse get(UUID projectId, UUID resourceId);

  /** Liste les ressources d'un projet. */
  PageResponse<ResourceResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie une ressource (capacité, disponibilité, coût, calendrier). */
  ResourceResponse update(UUID projectId, UUID resourceId, ResourceUpdateRequest request);

  /** Supprime logiquement une ressource. */
  void delete(UUID projectId, UUID resourceId);
}
