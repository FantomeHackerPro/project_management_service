package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.BaselineCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import java.util.UUID;

/**
 * Contrat de gestion des baselines de planification (PMS-PLAN-010).
 *
 * <p>Une baseline fige l'état planifié courant des activités d'un projet. Plusieurs baselines
 * approuvées peuvent coexister (CON-004) et restent identifiables par leur libellé de version.
 */
public interface BaselineService {

  /**
   * Crée une baseline à l'état {@code DRAFT}, avec les données figées des activités (PMS-PLAN-010).
   */
  BaselineResponse create(UUID projectId, BaselineCreateRequest request);

  /** Consulte une baseline d'un projet (PMS-PLAN-010). */
  BaselineResponse get(UUID projectId, UUID baselineId);

  /** Liste les baselines d'un projet (PMS-PLAN-010). */
  PageResponse<BaselineResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Approuve une baseline {@code DRAFT} (PMS-PLAN-010). */
  BaselineResponse approve(UUID projectId, UUID baselineId);
}
