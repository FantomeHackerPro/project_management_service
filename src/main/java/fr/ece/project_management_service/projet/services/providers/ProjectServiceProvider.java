package fr.ece.project_management_service.projet.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.enums.ProjectStatus;
import fr.ece.project_management_service.organisation.services.OrganizationService;
import fr.ece.project_management_service.projet.dtos.request.ProjectCreateRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectResponse;
import fr.ece.project_management_service.projet.entities.Project;
import fr.ece.project_management_service.projet.mapper.ProjectMapper;
import fr.ece.project_management_service.projet.repository.ProjectRepository;
import fr.ece.project_management_service.projet.services.ProjectAuthorization;
import fr.ece.project_management_service.projet.services.ProjectService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ProjectService} (PMS-PRJ-001..005). */
@Service
@Transactional
public class ProjectServiceProvider implements ProjectService {

  private static final Set<String> SORTABLE = Set.of("name", "status", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "PROJECT";

  private final ProjectRepository projectRepository;
  private final OrganizationService organizationService;
  private final ProjectAuthorization authorization;
  private final ProjectMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ProjectServiceProvider(
      ProjectRepository projectRepository,
      OrganizationService organizationService,
      ProjectAuthorization authorization,
      ProjectMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.projectRepository = projectRepository;
    this.organizationService = organizationService;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public ProjectResponse create(ProjectCreateRequest request) {
    authorization.requireAuthorized(
        "project.create", RESOURCE_TYPE, null, request.organizationId(), null);
    String actor = authorization.actorId();
    requireOrganizationAffiliation(request.organizationId(), actor);
    requireValidDateRange(request.startDate(), request.endDate());

    Project project = new Project();
    project.setOrganizationId(request.organizationId());
    project.setCreatorUserId(actor);
    project.setName(request.name());
    project.setDescription(request.description());
    project.setStatus(ProjectStatus.ACTIVE);
    project.setStartDate(request.startDate());
    project.setEndDate(request.endDate());
    project.setCreatedBy(actor);
    project.setUpdatedBy(actor);
    Project saved = projectRepository.save(project);
    publish(actor, AuditAction.CREATE, saved, Map.of("name", saved.getName()));
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public ProjectResponse get(UUID projectId) {
    authorization.requireAuthorized(
        "project.read", RESOURCE_TYPE, projectId.toString(), null, projectId);
    Project project = authorization.requireProject(projectId);
    authorization.requireViewable(project, authorization.actorId());
    return mapper.toResponse(project);
  }

  @Override
  public ProjectResponse update(UUID projectId, ProjectUpdateRequest request) {
    authorization.requireAuthorized(
        "project.update", RESOURCE_TYPE, projectId.toString(), null, projectId);
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);
    requireValidDateRange(request.startDate(), request.endDate());

    project.setName(request.name());
    project.setDescription(request.description());
    project.setStatus(request.status());
    project.setStartDate(request.startDate());
    project.setEndDate(request.endDate());
    project.setUpdatedBy(actor);
    Project saved = projectRepository.save(project);
    publish(
        actor,
        AuditAction.UPDATE,
        saved,
        Map.of("name", saved.getName(), "status", saved.getStatus().name()));
    return mapper.toResponse(saved);
  }

  @Override
  public ProjectResponse archive(UUID projectId) {
    authorization.requireAuthorized(
        "project.archive", RESOURCE_TYPE, projectId.toString(), null, projectId);
    return changeStatus(projectId, ProjectStatus.ARCHIVED, AuditAction.ARCHIVE);
  }

  @Override
  public ProjectResponse restore(UUID projectId) {
    authorization.requireAuthorized(
        "project.restore", RESOURCE_TYPE, projectId.toString(), null, projectId);
    return changeStatus(projectId, ProjectStatus.ACTIVE, AuditAction.RESTORE);
  }

  @Override
  public void delete(UUID projectId) {
    authorization.requireAuthorized(
        "project.delete", RESOURCE_TYPE, projectId.toString(), null, projectId);
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);
    project.setDeletedAt(Instant.now());
    project.setUpdatedBy(actor);
    Project saved = projectRepository.save(project);
    publish(actor, AuditAction.DELETE, saved, Map.of("name", saved.getName()));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ProjectResponse> listVisible(Integer page, Integer size, String sort) {
    authorization.requireAuthorized("project.read", RESOURCE_TYPE, null, null, null);
    String actor = authorization.actorId();
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Project> result =
        projectRepository.findVisibleToActor(actor, MembershipStatus.ACTIVE, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean isCreator(UUID projectId, String userId) {
    return projectRepository
        .findByIdAndDeletedAtIsNull(projectId)
        .map(project -> project.getCreatorUserId().equals(userId))
        .orElse(false);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean isAccessible(UUID projectId, String userId) {
    return projectRepository
        .findByIdAndDeletedAtIsNull(projectId)
        .map(
            project ->
                project.getCreatorUserId().equals(userId)
                    || authorization.isActiveMember(projectId, userId))
        .orElse(false);
  }

  private ProjectResponse changeStatus(UUID projectId, ProjectStatus status, AuditAction action) {
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);
    project.setStatus(status);
    project.setUpdatedBy(actor);
    Project saved = projectRepository.save(project);
    publish(actor, action, saved, Map.of("status", saved.getStatus().name()));
    return mapper.toResponse(saved);
  }

  /** Journalise l'opération sensible dans la piste d'audit (CON-005, PMS §11). */
  private void publish(
      String actor, AuditAction action, Project project, Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "PROJECT",
            project.getId() == null ? null : project.getId().toString(),
            project.getOrganizationId(),
            project.getId(),
            summary));
  }

  /**
   * Un projet ne peut être créé que par un acteur rattaché à l'organisation (Owner ou membre actif
   * — PMS-PRJ-001 / PMS-ORG-008). Le contrôle passe par le contrat inter-modules {@link
   * OrganizationService} (aucun accès aux repositories d'{@code organisation}).
   */
  private void requireOrganizationAffiliation(UUID organizationId, String actor) {
    if (!organizationService.isOwner(organizationId, actor)
        && !organizationService.isActiveMember(organizationId, actor)) {
      throw new AccessDeniedException(
          "L'acteur n'appartient pas à l'organisation cible du projet.");
    }
  }

  private void requireValidDateRange(LocalDate startDate, LocalDate endDate) {
    if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
      throw new BusinessRuleViolationException(
          "La date de fin doit être postérieure ou égale à la date de début.");
    }
  }
}
