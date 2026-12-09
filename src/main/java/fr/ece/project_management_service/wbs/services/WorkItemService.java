package fr.ece.project_management_service.wbs.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemMoveRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.util.UUID;

/**
 * Contrat de gestion de la structure de découpage (WBS) — PMS-WBS-001..005.
 *
 * <p>Cette interface est également un <strong>contrat inter-modules</strong> : les modules
 * postérieurs ({@code planification}, {@code ressource}, …) s'y réfèrent pour manipuler les
 * éléments WBS, sans jamais accéder au repository du module {@code wbs} (ARC-012/ARC-016).
 */
public interface WorkItemService {

  /** Crée un élément WBS dans un projet (PMS-WBS-001/002). */
  WorkItemResponse create(UUID projectId, WorkItemCreateRequest request);

  /** Consulte un élément WBS d'un projet (PMS-WBS-001). */
  WorkItemResponse get(UUID projectId, UUID workItemId);

  /** Liste les éléments WBS d'un projet (ordre conservé — PMS-WBS-005). */
  PageResponse<WorkItemResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie les attributs d'un élément WBS (PMS-WBS-002). */
  WorkItemResponse update(UUID projectId, UUID workItemId, WorkItemUpdateRequest request);

  /**
   * Déplace/réordonne un élément WBS dans la hiérarchie (PMS-WBS-001/005).
   *
   * <p>Refuse toute opération qui créerait un <strong>cycle hiérarchique</strong> (CON-004) : un
   * élément ne peut pas devenir son propre ancêtre.
   */
  WorkItemResponse move(UUID projectId, UUID workItemId, WorkItemMoveRequest request);

  /** Supprime logiquement un élément WBS (BP-027). */
  void delete(UUID projectId, UUID workItemId);
}
