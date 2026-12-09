package fr.ece.project_management_service.audit.controllers.api;

import fr.ece.project_management_service.audit.dtos.response.AuditRecordResponse;
import fr.ece.project_management_service.audit.services.AuditService;
import fr.ece.project_management_service.configs.web.PageResponse;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de consultation de la piste d'audit (PMS §11). Lecture seule, aucune entité JPA exposée
 * (BP-003).
 */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/audit",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class AuditRecordRestController {

  private final AuditService auditService;

  public AuditRecordRestController(AuditService auditService) {
    this.auditService = auditService;
  }

  @GetMapping
  public PageResponse<AuditRecordResponse> list(
      @PathVariable UUID projectId,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sort) {
    return auditService.listForProject(projectId, page, size, sort);
  }
}
