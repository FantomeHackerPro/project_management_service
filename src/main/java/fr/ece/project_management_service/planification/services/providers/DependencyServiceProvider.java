package fr.ece.project_management_service.planification.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.planification.dtos.request.DependencyCreateRequest;
import fr.ece.project_management_service.planification.dtos.request.DependencyUpdateRequest;
import fr.ece.project_management_service.planification.dtos.response.DependencyResponse;
import fr.ece.project_management_service.planification.entities.Dependency;
import fr.ece.project_management_service.planification.mapper.DependencyMapper;
import fr.ece.project_management_service.planification.repository.DependencyRepository;
import fr.ece.project_management_service.planification.services.DependencyService;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link DependencyService} (PMS-PLAN-002/003).
 *
 * <p>Refuse toute dépendance qui créerait un <strong>cycle</strong> dans le graphe des activités
 * (CON-004) : avant l'ajout d'une arête {@code prédécesseur → successeur}, le graphe est parcouru
 * depuis le successeur pour vérifier que le prédécesseur n'y est pas déjà atteignable.
 */
@Service
@Transactional
public class DependencyServiceProvider implements DependencyService {

  private static final Set<String> SORTABLE = Set.of("type", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "PLANNING_DEPENDENCY";
  private static final String ACTION = "planning.dependency.manage";

  private final DependencyRepository dependencyRepository;
  private final PlanificationAuthorization authorization;
  private final DependencyMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public DependencyServiceProvider(
      DependencyRepository dependencyRepository,
      PlanificationAuthorization authorization,
      DependencyMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.dependencyRepository = dependencyRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public DependencyResponse create(UUID projectId, DependencyCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    if (request.predecessorId().equals(request.successorId())) {
      throw new BusinessRuleViolationException(
          "Une activité ne peut pas dépendre d'elle-même (cycle interdit).");
    }
    authorization.requireWorkItem(projectId, request.predecessorId());
    authorization.requireWorkItem(projectId, request.successorId());
    if (dependencyRepository.existsByPredecessorIdAndSuccessorIdAndTypeAndDeletedAtIsNull(
        request.predecessorId(), request.successorId(), request.type())) {
      throw new BusinessRuleViolationException("Cette dépendance existe déjà pour ce type.");
    }
    requireNoCycle(projectId, request.predecessorId(), request.successorId());

    Dependency dependency = new Dependency();
    dependency.setProjectId(projectId);
    dependency.setPredecessorId(request.predecessorId());
    dependency.setSuccessorId(request.successorId());
    dependency.setType(request.type());
    dependency.setLag(request.lag() == null ? BigDecimal.ZERO : request.lag());
    dependency.setCreatedBy(actor);
    dependency.setUpdatedBy(actor);
    Dependency saved = dependencyRepository.save(dependency);
    publish(actor, AuditAction.CREATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public DependencyResponse get(UUID projectId, UUID dependencyId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, dependencyId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireDependency(projectId, dependencyId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<DependencyResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Dependency> result =
        dependencyRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public DependencyResponse update(
      UUID projectId, UUID dependencyId, DependencyUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, dependencyId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Dependency dependency = authorization.requireDependency(projectId, dependencyId);
    if (!dependency.getType().equals(request.type())
        && dependencyRepository.existsByPredecessorIdAndSuccessorIdAndTypeAndDeletedAtIsNull(
            dependency.getPredecessorId(), dependency.getSuccessorId(), request.type())) {
      throw new BusinessRuleViolationException("Cette dépendance existe déjà pour ce type.");
    }
    dependency.setType(request.type());
    dependency.setLag(request.lag() == null ? BigDecimal.ZERO : request.lag());
    dependency.setUpdatedBy(actor);
    Dependency saved = dependencyRepository.save(dependency);
    publish(actor, AuditAction.UPDATE, saved, Map.of("type", saved.getType().name()));
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID dependencyId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, dependencyId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Dependency dependency = authorization.requireDependency(projectId, dependencyId);
    dependency.setDeletedAt(Instant.now());
    dependency.setUpdatedBy(actor);
    Dependency saved = dependencyRepository.save(dependency);
    publish(actor, AuditAction.DELETE, saved, Map.of("type", saved.getType().name()));
  }

  /**
   * Refuse une arête qui créerait un cycle (CON-004) : recherche, depuis le successeur, d'un chemin
   * menant au prédécesseur (parcours en profondeur borné par les nœuds visités).
   */
  private void requireNoCycle(UUID projectId, UUID predecessorId, UUID successorId) {
    Map<UUID, List<UUID>> next = new HashMap<>();
    for (Dependency existing : dependencyRepository.findByProjectIdAndDeletedAtIsNull(projectId)) {
      next.computeIfAbsent(existing.getPredecessorId(), key -> new ArrayList<>())
          .add(existing.getSuccessorId());
    }
    Set<UUID> visited = new HashSet<>();
    Deque<UUID> stack = new ArrayDeque<>();
    stack.push(successorId);
    while (!stack.isEmpty()) {
      UUID current = stack.pop();
      if (!visited.add(current)) {
        continue;
      }
      if (current.equals(predecessorId)) {
        throw new BusinessRuleViolationException(
            "Dépendance circulaire interdite entre activités (CON-004).");
      }
      for (UUID nextId : next.getOrDefault(current, List.of())) {
        stack.push(nextId);
      }
    }
  }

  private void publish(
      String actor, AuditAction action, Dependency dependency, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "DEPENDENCY",
            dependency.getId() == null ? null : dependency.getId().toString(),
            null,
            dependency.getProjectId(),
            summary));
  }
}
