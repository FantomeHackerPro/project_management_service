package fr.ece.project_management_service.planification.services.providers;

import fr.ece.project_management_service.planification.dtos.response.SchedulingResultResponse;
import fr.ece.project_management_service.planification.repository.ConstraintRepository;
import fr.ece.project_management_service.planification.repository.DependencyRepository;
import fr.ece.project_management_service.planification.scheduling.SchedulingStrategy;
import fr.ece.project_management_service.planification.services.PlanificationAuthorization;
import fr.ece.project_management_service.planification.services.SchedulingService;
import fr.ece.project_management_service.projet.dtos.response.ProjectResponse;
import fr.ece.project_management_service.projet.services.ProjectService;
import fr.ece.project_management_service.wbs.dtos.request.WorkItemUpdateRequest;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import fr.ece.project_management_service.wbs.services.WorkItemService;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation du contrat {@link SchedulingService} (PMS-PLAN-007/009).
 *
 * <p>Assemble les entrées (activités du projet, dépendances, contraintes) puis délègue le calcul à
 * une {@link SchedulingStrategy} remplaçable (OQ-006). Les dates recalculées sont persistées via le
 * <strong>contrat inter-modules</strong> {@link WorkItemService} — jamais par accès direct au
 * module {@code wbs} (ARC-012).
 */
@Service
@Transactional
public class SchedulingServiceProvider implements SchedulingService {

  private static final String RESOURCE_TYPE = "PLANNING_SCHEDULE";
  private static final String ACTION = "planning.schedule.recalculate";

  private final DependencyRepository dependencyRepository;
  private final ConstraintRepository constraintRepository;
  private final PlanificationAuthorization authorization;
  private final ProjectService projectService;
  private final WorkItemService workItemService;
  private final SchedulingStrategy schedulingStrategy;

  public SchedulingServiceProvider(
      DependencyRepository dependencyRepository,
      ConstraintRepository constraintRepository,
      PlanificationAuthorization authorization,
      ProjectService projectService,
      WorkItemService workItemService,
      SchedulingStrategy schedulingStrategy) {
    this.dependencyRepository = dependencyRepository;
    this.constraintRepository = constraintRepository;
    this.authorization = authorization;
    this.projectService = projectService;
    this.workItemService = workItemService;
    this.schedulingStrategy = schedulingStrategy;
  }

  @Override
  public SchedulingResultResponse recalculate(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    ProjectResponse project = projectService.get(projectId);
    Instant projectStart =
        project.startDate() == null
            ? Instant.now()
            : project.startDate().atStartOfDay(ZoneOffset.UTC).toInstant();

    List<WorkItemResponse> items = authorization.allWorkItems(projectId);
    List<SchedulingStrategy.Activity> activities =
        items.stream()
            .map(
                item ->
                    new SchedulingStrategy.Activity(
                        item.id(), item.duration(), item.plannedStart(), item.plannedEnd()))
            .toList();
    List<SchedulingStrategy.Dependency> dependencies =
        dependencyRepository.findByProjectIdAndDeletedAtIsNull(projectId).stream()
            .map(
                dependency ->
                    new SchedulingStrategy.Dependency(
                        dependency.getPredecessorId(),
                        dependency.getSuccessorId(),
                        dependency.getType(),
                        dependency.getLag()))
            .toList();
    List<SchedulingStrategy.Constraint> constraints =
        constraintRepository.findByProjectIdAndDeletedAtIsNull(projectId).stream()
            .map(
                constraint ->
                    new SchedulingStrategy.Constraint(
                        constraint.getWorkItemId(),
                        constraint.getType(),
                        constraint.getConstraintDate()))
            .toList();

    SchedulingStrategy.Outcome outcome =
        schedulingStrategy.schedule(
            new SchedulingStrategy.Input(
                projectId, projectStart, activities, dependencies, constraints));

    Map<UUID, SchedulingStrategy.Schedule> schedules =
        outcome.activities().stream()
            .collect(
                Collectors.toMap(
                    SchedulingStrategy.Schedule::workItemId, Function.identity(), (a, b) -> a));

    int updated = 0;
    for (WorkItemResponse item : items) {
      SchedulingStrategy.Schedule schedule = schedules.get(item.id());
      if (schedule == null) {
        continue;
      }
      if (!Objects.equals(item.plannedStart(), schedule.plannedStart())
          || !Objects.equals(item.plannedEnd(), schedule.plannedEnd())) {
        workItemService.update(
            projectId,
            item.id(),
            new WorkItemUpdateRequest(
                item.type(),
                item.name(),
                item.description(),
                item.duration(),
                schedule.plannedStart(),
                schedule.plannedEnd(),
                item.status()));
        updated++;
      }
    }
    return new SchedulingResultResponse(
        projectId, Instant.now(), updated, outcome.criticalPath(), outcome.warnings());
  }
}
