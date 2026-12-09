package fr.ece.project_management_service.finance.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.finance.dtos.request.CostRecordCreateRequest;
import fr.ece.project_management_service.finance.dtos.response.CostRecordResponse;
import java.util.UUID;

/** Contrat de gestion des coûts planifiés/réalisés d'un projet (PMS-FIN-002/003). */
public interface CostService {

  /** Enregistre un coût rattaché au périmètre d'un projet (PMS-FIN-002/003). */
  CostRecordResponse create(UUID projectId, CostRecordCreateRequest request);

  /** Consulte un coût d'un projet (PMS-FIN-003). */
  CostRecordResponse get(UUID projectId, UUID costId);

  /** Liste les coûts d'un projet (PMS-FIN-003). */
  PageResponse<CostRecordResponse> list(UUID projectId, Integer page, Integer size, String sort);
}
