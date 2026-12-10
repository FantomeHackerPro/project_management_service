package fr.ece.project_management_service.ressource.services.providers;

import fr.ece.project_management_service.ressource.dtos.response.LoadConflictResponse;
import fr.ece.project_management_service.ressource.entities.Resource;
import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import fr.ece.project_management_service.ressource.repository.ResourceAssignmentRepository;
import fr.ece.project_management_service.ressource.repository.ResourceRepository;
import fr.ece.project_management_service.ressource.services.LoadConflictService;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Détection de conflits de charge — implémentation <strong>provisoire et remplaçable</strong>
 * (OQ-007).
 *
 * <p>Règle retenue par défaut : pour une ressource dont la capacité est renseignée, on compare le
 * total des unités affectées à cette capacité ; si le total la dépasse, la ressource est en
 * surcharge sur la période couverte par ses affectations. La disponibilité ({@code availability})
 * est persistée mais ses modalités d'application restent à valider (OQ-007) : elles sont isolées
 * ici, derrière l'interface {@link LoadConflictService}, sans impacter les services appelants.
 *
 * <p>La détection est <strong>non destructive</strong> : aucune affectation n'est modifiée ; seules
 * des pistes de résolution explicables sont proposées (PMS-RES-004/005).
 */
@Service
@Transactional(readOnly = true)
public class SimpleLoadConflictService implements LoadConflictService {

  private static final String RESOURCE_TYPE = "RESOURCE_LOAD";
  private static final String ACTION = "resource.load.read";

  private final ResourceRepository resourceRepository;
  private final ResourceAssignmentRepository assignmentRepository;
  private final ResourceAuthorization authorization;

  public SimpleLoadConflictService(
      ResourceRepository resourceRepository,
      ResourceAssignmentRepository assignmentRepository,
      ResourceAuthorization authorization) {
    this.resourceRepository = resourceRepository;
    this.assignmentRepository = assignmentRepository;
    this.authorization = authorization;
  }

  @Override
  public List<LoadConflictResponse> detect(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    List<LoadConflictResponse> conflicts = new ArrayList<>();
    for (Resource resource : resourceRepository.findByProjectIdAndDeletedAtIsNull(projectId)) {
      LoadConflictResponse conflict = detectForResource(resource);
      if (conflict != null) {
        conflicts.add(conflict);
      }
    }
    return conflicts;
  }

  private LoadConflictResponse detectForResource(Resource resource) {
    BigDecimal capacity = effectiveCapacity(resource);
    if (capacity == null) {
      return null;
    }
    List<ResourceAssignment> assignments =
        assignmentRepository.findByResourceIdAndDeletedAtIsNull(resource.getId());
    BigDecimal assignedUnits = BigDecimal.ZERO;
    Instant periodStart = null;
    Instant periodEnd = null;
    for (ResourceAssignment assignment : assignments) {
      assignedUnits = assignedUnits.add(assignment.getUnits());
      periodStart = earlier(periodStart, assignment.getPeriodStart());
      periodEnd = later(periodEnd, assignment.getPeriodEnd());
    }
    if (assignedUnits.compareTo(capacity) <= 0) {
      return null;
    }
    BigDecimal overload = assignedUnits.subtract(capacity);
    List<String> suggestions =
        List.of(
            "Réduire la charge affectée de " + overload.toPlainString() + " unités.",
            "Augmenter la capacité de la ressource de " + overload.toPlainString() + " unités.",
            "Étaler la charge sur une période plus longue.");
    return new LoadConflictResponse(
        resource.getId(),
        resource.getName(),
        periodStart,
        periodEnd,
        assignedUnits,
        capacity,
        true,
        suggestions);
  }

  /**
   * Capacité effective retenue pour le contrôle de charge. Point de remplacement : l'application de
   * la disponibilité ({@code availability}) sera affinée ici (OQ-007).
   */
  private BigDecimal effectiveCapacity(Resource resource) {
    return resource.getCapacity();
  }

  private Instant earlier(Instant current, Instant candidate) {
    if (candidate == null) {
      return current;
    }
    return current == null || candidate.isBefore(current) ? candidate : current;
  }

  private Instant later(Instant current, Instant candidate) {
    if (candidate == null) {
      return current;
    }
    return current == null || candidate.isAfter(current) ? candidate : current;
  }
}
