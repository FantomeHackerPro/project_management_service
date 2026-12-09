package fr.ece.project_management_service.audit.services;

import fr.ece.project_management_service.audit.dtos.response.AuditRecordResponse;
import fr.ece.project_management_service.configs.web.PageResponse;
import java.util.UUID;

/** Contrat de consultation de la piste d'audit (PMS §11). */
public interface AuditService {

  /**
   * Liste la piste d'audit d'un projet, dans le périmètre de l'acteur courant (PMS-REP-005).
   *
   * <p>L'accès au projet est vérifié en amont via {@link AuditScopeVerifier} : un acteur hors
   * périmètre reçoit un refus (403), un projet inconnu un 404 (anti-IDOR).
   */
  PageResponse<AuditRecordResponse> listForProject(
      UUID projectId, Integer page, Integer size, String sort);
}
