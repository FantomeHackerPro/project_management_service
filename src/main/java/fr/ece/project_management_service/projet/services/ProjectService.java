package fr.ece.project_management_service.projet.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.projet.dtos.request.ProjectCreateRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectResponse;
import java.util.UUID;

/**
 * Contrat de gestion des projets (PMS-PRJ-001..005).
 *
 * <p>Cette interface est également le <strong>contrat inter-modules</strong> : les modules
 * postérieurs ({@code wbs}, {@code planification}, …) s'y réfèrent pour vérifier le périmètre
 * d'accès d'un projet, sans jamais accéder à ses repositories (ARC-012).
 */
public interface ProjectService {

  /** Crée un projet au sein d'une organisation ; l'acteur en devient le créateur (PMS-PRJ-001). */
  ProjectResponse create(ProjectCreateRequest request);

  /** Consulte un projet visible par l'acteur (PMS-PRJ-002). */
  ProjectResponse get(UUID projectId);

  /** Modifie les métadonnées d'un projet (créateur — PMS-PRJ-003). */
  ProjectResponse update(UUID projectId, ProjectUpdateRequest request);

  /** Archive un projet (créateur — PMS-PRJ-004). */
  ProjectResponse archive(UUID projectId);

  /** Restaure un projet archivé (créateur — PMS-PRJ-004). */
  ProjectResponse restore(UUID projectId);

  /** Supprime logiquement un projet (créateur — PMS-PRJ-005 / BP-027). */
  void delete(UUID projectId);

  /** Liste les projets visibles par l'acteur (créateur ou membre actif). */
  PageResponse<ProjectResponse> listVisible(Integer page, Integer size, String sort);

  /** L'utilisateur est-il le créateur du projet ? (contrat inter-modules — PMS-PRJ-007). */
  boolean isCreator(UUID projectId, String userId);

  /** L'utilisateur peut-il accéder au projet ? (contrat inter-modules — PMS-PRJ-002). */
  boolean isAccessible(UUID projectId, String userId);
}
