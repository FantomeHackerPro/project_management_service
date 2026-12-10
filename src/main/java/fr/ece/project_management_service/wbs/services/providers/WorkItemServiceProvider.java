package fr.ece.project_management_service.wbs.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemCreateRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemMoveRequest;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.entities.WorkItem;
import fr.ece.project_management_service.wbs.mapper.WorkItemMapper;
import fr.ece.project_management_service.wbs.repository.WorkItemRepository;
import fr.ece.project_management_service.wbs.services.WorkItemAuthorization;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link WorkItemService} (PMS-WBS-001..005).
 *
 * <p>Garantit l'absence de <strong>cycle hiérarchique</strong> (CON-004) : avant tout déplacement,
 * la chaîne d'ancêtres du nouveau parent est parcourue ; si l'élément déplacé y apparaît, la règle
 * est violée (422). L'ordre des frères est maintenu contigu (0..n-1) à chaque création ou
 * déplacement (PMS-WBS-005).
 */
@Service
@Transactional
public class WorkItemServiceProvider implements WorkItemService {

  private static final Set<String> SORTABLE = Set.of("sortOrder", "name", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "WBS_ITEM";

  private final WorkItemRepository workItemRepository;
  private final WorkItemAuthorization authorization;
  private final WorkItemMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public WorkItemServiceProvider(
      WorkItemRepository workItemRepository,
      WorkItemAuthorization authorization,
      WorkItemMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.workItemRepository = workItemRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public WorkItemResponse create(UUID projectId, WorkItemCreateRequest request) {
    authorization.requireAuthorized("wbs.item.create", RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    if (request.parentId() != null) {
      authorization.requireWorkItem(projectId, request.parentId());
    }

    WorkItem item = new WorkItem();
    item.setProjectId(projectId);
    item.setParentId(request.parentId());
    item.setType(request.type());
    item.setName(request.name());
    item.setDescription(request.description());
    item.setDuration(request.duration());
    item.setPlannedStart(request.plannedStart());
    item.setPlannedEnd(request.plannedEnd());
    item.setStatus(WorkItemStatus.TODO);
    item.setSortOrder(nextSortOrder(projectId, request.parentId()));
    item.setCreatedBy(actor);
    item.setUpdatedBy(actor);
    WorkItem saved = workItemRepository.save(item);
    publish(actor, AuditAction.CREATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public WorkItemResponse get(UUID projectId, UUID workItemId) {
    authorization.requireAuthorized(
        "wbs.item.read", RESOURCE_TYPE, workItemId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireWorkItem(projectId, workItemId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<WorkItemResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized("wbs.item.read", RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String effectiveSort = (sort == null || sort.isBlank()) ? "sortOrder,asc" : sort;
    Pageable pageable = PagingSupport.toPageable(page, size, effectiveSort, SORTABLE);
    Page<WorkItem> result =
        workItemRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public WorkItemResponse update(UUID projectId, UUID workItemId, WorkItemUpdateRequest request) {
    authorization.requireAuthorized(
        "wbs.item.update", RESOURCE_TYPE, workItemId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    WorkItem item = authorization.requireWorkItem(projectId, workItemId);
    item.setType(request.type());
    item.setName(request.name());
    item.setDescription(request.description());
    item.setDuration(request.duration());
    item.setPlannedStart(request.plannedStart());
    item.setPlannedEnd(request.plannedEnd());
    item.setStatus(request.status());
    item.setUpdatedBy(actor);
    WorkItem saved = workItemRepository.save(item);
    publish(actor, AuditAction.UPDATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  public WorkItemResponse move(UUID projectId, UUID workItemId, WorkItemMoveRequest request) {
    authorization.requireAuthorized(
        "wbs.item.move", RESOURCE_TYPE, workItemId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    WorkItem item = authorization.requireWorkItem(projectId, workItemId);
    UUID previousParentId = item.getParentId();
    UUID newParentId = request.parentId();
    if (newParentId != null) {
      authorization.requireWorkItem(projectId, newParentId);
    }
    requireNoCycle(projectId, workItemId, newParentId);

    item.setParentId(newParentId);
    item.setUpdatedBy(actor);

    List<WorkItem> toSave = new ArrayList<>();
    toSave.addAll(reindexSiblings(projectId, newParentId, item, true, request.position()));
    if (!Objects.equals(previousParentId, newParentId)) {
      toSave.addAll(reindexSiblings(projectId, previousParentId, item, false, null));
    }
    workItemRepository.saveAll(toSave);
    publish(actor, AuditAction.UPDATE, item, Map.of("name", item.getName()));
    return mapper.toResponse(item);
  }

  @Override
  public void delete(UUID projectId, UUID workItemId) {
    authorization.requireAuthorized(
        "wbs.item.delete", RESOURCE_TYPE, workItemId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    WorkItem item = authorization.requireWorkItem(projectId, workItemId);
    if (workItemRepository.existsByProjectIdAndParentIdAndDeletedAtIsNull(projectId, workItemId)) {
      throw new BusinessRuleViolationException(
          "Impossible de supprimer un élément WBS comportant des sous-éléments.");
    }
    item.setDeletedAt(Instant.now());
    item.setUpdatedBy(actor);
    WorkItem saved = workItemRepository.save(item);
    publish(actor, AuditAction.DELETE, saved, Map.of("name", saved.getName()));
  }

  /** Position d'insertion à la fin des frères du parent visé (PMS-WBS-005). */
  private int nextSortOrder(UUID projectId, UUID parentId) {
    return findSiblings(projectId, parentId).size();
  }

  /**
   * Réordonne les frères d'un parent de façon contiguë (0..n-1). L'élément déplacé est toujours
   * exclu de la liste lue en base, puis réinséré à {@code position} (ou en fin si {@code null}) si
   * {@code insert} vaut {@code true}.
   */
  private List<WorkItem> reindexSiblings(
      UUID projectId, UUID parentId, WorkItem moved, boolean insert, Integer position) {
    List<WorkItem> siblings = new ArrayList<>(findSiblings(projectId, parentId));
    siblings.removeIf(sibling -> sibling.getId().equals(moved.getId()));
    if (insert) {
      int index = position == null ? siblings.size() : Math.min(position, siblings.size());
      siblings.add(index, moved);
    }
    for (int i = 0; i < siblings.size(); i++) {
      siblings.get(i).setSortOrder(i);
    }
    return siblings;
  }

  private List<WorkItem> findSiblings(UUID projectId, UUID parentId) {
    return parentId == null
        ? workItemRepository.findByProjectIdAndParentIdIsNullAndDeletedAtIsNullOrderBySortOrderAsc(
            projectId)
        : workItemRepository.findByProjectIdAndParentIdAndDeletedAtIsNullOrderBySortOrderAsc(
            projectId, parentId);
  }

  /**
   * Refuse un déplacement qui ferait de l'élément son propre ancêtre (CON-004). Parcourt la chaîne
   * des ancêtres du nouveau parent ; la détection est bornée par un ensemble de nœuds visités afin
   * de rester sûre même en cas de données incohérentes.
   */
  private void requireNoCycle(UUID projectId, UUID workItemId, UUID newParentId) {
    Set<UUID> visited = new HashSet<>();
    UUID cursor = newParentId;
    while (cursor != null && visited.add(cursor)) {
      if (cursor.equals(workItemId)) {
        throw new BusinessRuleViolationException(
            "Un élément WBS ne peut pas devenir son propre ancêtre (cycle interdit).");
      }
      cursor =
          workItemRepository
              .findByIdAndDeletedAtIsNull(cursor)
              .map(WorkItem::getParentId)
              .orElse(null);
    }
  }

  /** Journalise l'opération sensible dans la piste d'audit (CON-005, PMS §11). */
  private void publish(
      String actor, AuditAction action, WorkItem item, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "WORK_ITEM",
            item.getId() == null ? null : item.getId().toString(),
            null,
            item.getProjectId(),
            summary));
  }
}
