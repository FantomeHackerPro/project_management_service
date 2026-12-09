package fr.ece.project_management_service.finance.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.finance.dtos.request.BudgetCreateRequest;
import fr.ece.project_management_service.finance.dtos.request.BudgetUpdateRequest;
import fr.ece.project_management_service.finance.dtos.response.BudgetResponse;
import java.util.UUID;

/** Contrat de gestion des enveloppes budgétaires d'un projet (PMS-FIN-001/005). */
public interface BudgetService {

  /** Crée une enveloppe budgétaire dans le périmètre d'un projet (PMS-FIN-001). */
  BudgetResponse create(UUID projectId, BudgetCreateRequest request);

  /** Consulte une enveloppe budgétaire d'un projet (PMS-FIN-001). */
  BudgetResponse get(UUID projectId, UUID budgetId);

  /** Liste les enveloppes budgétaires d'un projet (PMS-FIN-001). */
  PageResponse<BudgetResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Modifie une enveloppe budgétaire (PMS-FIN-001/005). */
  BudgetResponse update(UUID projectId, UUID budgetId, BudgetUpdateRequest request);

  /** Supprime logiquement une enveloppe budgétaire (BP-027). */
  void delete(UUID projectId, UUID budgetId);
}
