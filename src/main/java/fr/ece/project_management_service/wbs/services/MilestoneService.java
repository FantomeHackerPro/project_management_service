package fr.ece.project_management_service.wbs.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.MilestoneResponse;
import java.util.UUID;

/** Contrat de gestion des jalons d'un projet (PMS-WBS-003). */
public interface MilestoneService {

  /** Crée un jalon dans un projet (PMS-WBS-003). */
  MilestoneResponse create(UUID projectId, MilestoneCreateRequest request);

  /** Consulte un jalon d'un projet (PMS-WBS-003). */
  MilestoneResponse get(UUID projectId, UUID milestoneId);

  /** Liste les jalons d'un projet (ordre chronologique). */
  PageResponse<MilestoneResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie un jalon (PMS-WBS-003). */
  MilestoneResponse update(UUID projectId, UUID milestoneId, MilestoneUpdateRequest request);

  /** Supprime logiquement un jalon (BP-027). */
  void delete(UUID projectId, UUID milestoneId);
}
