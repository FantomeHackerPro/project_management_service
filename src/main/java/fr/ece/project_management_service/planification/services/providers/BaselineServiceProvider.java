package fr.ece.project_management_service.planification.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.BaselineStatus;
import fr.ece.project_management_service.planification.dtos.request.BaselineCreateRequest;
import fr.ece.project_management_service.planification.dtos.response.BaselineResponse;
import fr.ece.project_management_service.planification.entities.Baseline;
import fr.ece.project_management_service.planification.entities.BaselineItem;
import fr.ece.project_management_service.planification.mapper.BaselineMapper;
import fr.ece.project_management_service.planification.repository.BaselineItemRepository;
import fr.ece.project_management_service.planification.repository.BaselineRepository;
import fr.ece.project_management_service.planification.services.BaselineService;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link BaselineService} (PMS-PLAN-010).
 *
 * <p>La création fige l'état planifié courant de chaque activité du projet dans {@link
 * BaselineItem} (données « frozen »). La baseline naît à l'état {@code DRAFT} puis peut être
 * approuvée. Plusieurs baselines approuvées peuvent coexister pour un même projet (CON-004) ; leur
 * libellé de version est unique.
 */
@Service
@Transactional
public class BaselineServiceProvider implements BaselineService {

  private static final Set<String> SORTABLE =
      Set.of("versionLabel", "referenceDate", "status", "createdAt");
  private static final String RESOURCE_TYPE = "PLANNING_BASELINE";
  private static final String ACTION = "planning.baseline.manage";
  private static final String APPROVE_ACTION = "planning.baseline.approve";

  private final BaselineRepository baselineRepository;
  private final BaselineItemRepository baselineItemRepository;
  private final PlanificationAuthorization authorization;
  private final BaselineMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public BaselineServiceProvider(
      BaselineRepository baselineRepository,
      BaselineItemRepository baselineItemRepository,
      PlanificationAuthorization authorization,
      BaselineMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.baselineRepository = baselineRepository;
    this.baselineItemRepository = baselineItemRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public BaselineResponse create(UUID projectId, BaselineCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    if (baselineRepository.existsByProjectIdAndVersionLabelAndDeletedAtIsNull(
        projectId, request.versionLabel())) {
      throw new BusinessRuleViolationException(
          "Une baseline portant ce libellé de version existe déjà pour ce projet.");
    }
    Baseline baseline = new Baseline();
    baseline.setProjectId(projectId);
    baseline.setVersionLabel(request.versionLabel());
    baseline.setReferenceDate(
        request.referenceDate() == null ? Instant.now() : request.referenceDate());
    baseline.setAuthorUserId(actor);
    baseline.setStatus(BaselineStatus.DRAFT);
    baseline.setCreatedBy(actor);
    baseline.setUpdatedBy(actor);
    Baseline saved = baselineRepository.save(baseline);

    List<BaselineItem> items = new ArrayList<>();
    for (WorkItemResponse item : authorization.allWorkItems(projectId)) {
      BaselineItem snapshot = new BaselineItem();
      snapshot.setBaselineId(saved.getId());
      snapshot.setWorkItemId(item.id());
      snapshot.setFrozenData(freeze(item));
      snapshot.setCreatedBy(actor);
      snapshot.setUpdatedBy(actor);
      items.add(snapshot);
    }
    baselineItemRepository.saveAll(items);
    publish(actor, AuditAction.CREATE, saved, Map.of("versionLabel", saved.getVersionLabel()));
    return mapper.toResponse(saved, items.size());
  }

  @Override
  @Transactional(readOnly = true)
  public BaselineResponse get(UUID projectId, UUID baselineId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, baselineId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    Baseline baseline = authorization.requireBaseline(projectId, baselineId);
    long itemCount = baselineItemRepository.countByBaselineIdAndDeletedAtIsNull(baselineId);
    return mapper.toResponse(baseline, itemCount);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<BaselineResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Baseline> result =
        baselineRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(
        result,
        baseline ->
            mapper.toResponse(
                baseline,
                baselineItemRepository.countByBaselineIdAndDeletedAtIsNull(baseline.getId())));
  }

  @Override
  public BaselineResponse approve(UUID projectId, UUID baselineId) {
    authorization.requireAuthorized(
        APPROVE_ACTION, RESOURCE_TYPE, baselineId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Baseline baseline = authorization.requireBaseline(projectId, baselineId);
    if (baseline.getStatus() == BaselineStatus.APPROVED) {
      throw new BusinessRuleViolationException("Cette baseline est déjà approuvée.");
    }
    baseline.setStatus(BaselineStatus.APPROVED);
    baseline.setUpdatedBy(actor);
    Baseline saved = baselineRepository.save(baseline);
    long itemCount = baselineItemRepository.countByBaselineIdAndDeletedAtIsNull(baselineId);
    publish(actor, AuditAction.UPDATE, saved, Map.of("status", saved.getStatus().name()));
    return mapper.toResponse(saved, itemCount);
  }

  /** Fige l'état planifié d'une activité (valeurs JSON-compatibles, instants en ISO-8601). */
  private Map<String, Object> freeze(WorkItemResponse item) {
    Map<String, Object> frozen = new HashMap<>();
    frozen.put("name", item.name());
    frozen.put("type", item.type() == null ? null : item.type().name());
    frozen.put("duration", item.duration());
    frozen.put("plannedStart", item.plannedStart() == null ? null : item.plannedStart().toString());
    frozen.put("plannedEnd", item.plannedEnd() == null ? null : item.plannedEnd().toString());
    frozen.put("status", item.status() == null ? null : item.status().name());
    return frozen;
  }

  private void publish(
      String actor, AuditAction action, Baseline baseline, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "BASELINE",
            baseline.getId() == null ? null : baseline.getId().toString(),
            null,
            baseline.getProjectId(),
            summary));
  }
}
