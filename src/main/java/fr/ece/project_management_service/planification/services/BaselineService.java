package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.planification.dtos.request.BaselineCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import java.util.UUID;

/**
 * Contrat de gestion des baselines de planification.
 *
 * <p>Une baseline fige l'état planifié courant des activités d'un projet. Plusieurs baselines
 * approuvées peuvent coexister et restent identifiables par leur libellé de version.
 */
public interface BaselineService {

  /** Crée une baseline à l'état {@code DRAFT}, avec les données figées des activités. */
  BaselineResponse create(UUID projectId, BaselineCreateRequest request);

  /** Consulte une baseline d'un projet. */
  BaselineResponse get(UUID projectId, UUID baselineId);

  /** Liste les baselines d'un projet. */
  PageResponse<BaselineResponse> list(UUID projectId, Integer page, Integer size, String sort);

  /** Approuve une baseline {@code DRAFT}. */
  BaselineResponse approve(UUID projectId, UUID baselineId);
}
