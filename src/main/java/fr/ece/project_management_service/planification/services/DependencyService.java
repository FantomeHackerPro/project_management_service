package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.DependencyCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.DependencyUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.DependencyResponse;
import java.util.UUID;

/**
 * Contrat de gestion des dépendances entre activités.
 *
 * <p>Les dépendances relient deux éléments WBS du même projet selon l'un des quatre types
 * (FS/SS/FF/SF). Toute création qui introduirait un <strong>cycle</strong> est refusée.
 */
public interface DependencyService {

  /** Crée une dépendance dans un projet. */
  DependencyResponse create(UUID projectId, DependencyCreateRequest request);

  /** Consulte une dépendance d'un projet. */
  DependencyResponse get(UUID projectId, UUID dependencyId);

  /** Liste les dépendances d'un projet. */
  PageResponse<DependencyResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie le type et le décalage d'une dépendance. */
  DependencyResponse update(UUID projectId, UUID dependencyId, DependencyUpdateRequest request);

  /** Supprime logiquement une dépendance. */
  void delete(UUID projectId, UUID dependencyId);
}
