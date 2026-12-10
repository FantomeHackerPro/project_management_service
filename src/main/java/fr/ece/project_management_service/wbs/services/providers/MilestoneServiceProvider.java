package fr.ece.project_management_service.wbs.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.MilestoneUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.MilestoneResponse;
import fr.ece.project_management_service.wbs.entities.Milestone;
import fr.ece.project_management_service.wbs.mapper.MilestoneMapper;
import fr.ece.project_management_service.wbs.repository.MilestoneRepository;
import fr.ece.project_management_service.wbs.services.MilestoneService;
import fr.ece.project_management_service.wbs.services.WorkItemAuthorization;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link MilestoneService} (PMS-WBS-003).
 *
 * <p>Un jalon peut référencer un élément WBS du <strong>même projet</strong> ; toute référence hors
 * projet est rejetée (introuvable). Modèle retenu : table dédiée (OPEN_QUESTIONS — à valider).
 */
@Service
@Transactional
public class MilestoneServiceProvider implements MilestoneService {

  private static final Set<String> SORTABLE = Set.of("date", "name", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "WBS_MILESTONE";
  private static final String ACTION = "wbs.milestone.manage";

  private final MilestoneRepository milestoneRepository;
  private final WorkItemAuthorization authorization;
  private final MilestoneMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public MilestoneServiceProvider(
      MilestoneRepository milestoneRepository,
      WorkItemAuthorization authorization,
      MilestoneMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.milestoneRepository = milestoneRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public MilestoneResponse create(UUID projectId, MilestoneCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    if (request.workItemId() != null) {
      authorization.requireWorkItem(projectId, request.workItemId());
    }

    Milestone milestone = new Milestone();
    milestone.setProjectId(projectId);
    milestone.setWorkItemId(request.workItemId());
    milestone.setName(request.name());
    milestone.setDate(request.date());
    milestone.setCreatedBy(actor);
    milestone.setUpdatedBy(actor);
    Milestone saved = milestoneRepository.save(milestone);
    publish(actor, AuditAction.CREATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public MilestoneResponse get(UUID projectId, UUID milestoneId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, milestoneId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireMilestone(projectId, milestoneId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<MilestoneResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String effectiveSort = (sort == null || sort.isBlank()) ? "date,asc" : sort;
    Pageable pageable = PagingSupport.toPageable(page, size, effectiveSort, SORTABLE);
    Page<Milestone> result =
        milestoneRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public MilestoneResponse update(
      UUID projectId, UUID milestoneId, MilestoneUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, milestoneId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Milestone milestone = authorization.requireMilestone(projectId, milestoneId);
    if (request.workItemId() != null) {
      authorization.requireWorkItem(projectId, request.workItemId());
    }
    milestone.setWorkItemId(request.workItemId());
    milestone.setName(request.name());
    milestone.setDate(request.date());
    milestone.setUpdatedBy(actor);
    Milestone saved = milestoneRepository.save(milestone);
    publish(actor, AuditAction.UPDATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID milestoneId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, milestoneId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Milestone milestone = authorization.requireMilestone(projectId, milestoneId);
    milestone.setDeletedAt(Instant.now());
    milestone.setUpdatedBy(actor);
    Milestone saved = milestoneRepository.save(milestone);
    publish(actor, AuditAction.DELETE, saved, Map.of("name", saved.getName()));
  }

  /** Journalise l'opération sensible dans la piste d'audit (CON-005, PMS §11). */
  private void publish(
      String actor, AuditAction action, Milestone milestone, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "MILESTONE",
            milestone.getId() == null ? null : milestone.getId().toString(),
            null,
            milestone.getProjectId(),
            summary));
  }
}
