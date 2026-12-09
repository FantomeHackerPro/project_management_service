package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.ressource.dtos.request.OverloadExceptionCreateRequest;
import fr.ece.project_management_service.ressource.dtos.response.OverloadExceptionResponse;
import java.util.UUID;

/** Contrat de gestion des exceptions de surcharge confirmées (PMS-RES-006). */
public interface OverloadExceptionService {

  /**
   * Confirme explicitement une exception de surcharge (PMS-RES-006 — soumis à permission, audité).
   */
  OverloadExceptionResponse create(UUID projectId, OverloadExceptionCreateRequest request);

  /** Consulte une exception de surcharge d'un projet (PMS-RES-006). */
  OverloadExceptionResponse get(UUID projectId, UUID exceptionId);

  /** Liste les exceptions de surcharge d'un projet (PMS-RES-006). */
  PageResponse<OverloadExceptionResponse> list(
      UUID projectId, Integer page, Integer size, String sort);
}
