package fr.ece.project_management_service.projet.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.projet.dtos.request.ProjectMemberAddRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectMembershipUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectMembershipResponse;
import fr.ece.project_management_service.projet.entities.Project;
import fr.ece.project_management_service.projet.entities.ProjectMembership;
import fr.ece.project_management_service.projet.mapper.ProjectMembershipMapper;
import fr.ece.project_management_service.projet.repository.ProjectMembershipRepository;
import fr.ece.project_management_service.projet.services.ProjectAuthorization;
import fr.ece.project_management_service.projet.services.ProjectMembershipService;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link ProjectMembershipService} (PMS-PRJ-006). */
@Service
@Transactional
public class ProjectMembershipServiceProvider implements ProjectMembershipService {

  private static final Set<String> SORTABLE = Set.of("createdAt", "role", "status");
  private static final String RESOURCE_TYPE = "PROJECT_MEMBERSHIP";

  private final ProjectMembershipRepository membershipRepository;
  private final ProjectAuthorization authorization;
  private final ProjectMembershipMapper mapper;
  private final AuditEventPublisher auditPublisher;

  public ProjectMembershipServiceProvider(
      ProjectMembershipRepository membershipRepository,
      ProjectAuthorization authorization,
      ProjectMembershipMapper mapper,
      AuditEventPublisher auditPublisher) {
    this.membershipRepository = membershipRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.auditPublisher = auditPublisher;
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ProjectMembershipResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(
        "project.membership.read", RESOURCE_TYPE, null, null, projectId);
    Project project = authorization.requireProject(projectId);
    authorization.requireViewable(project, authorization.actorId());
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    return PageResponse.from(
        membershipRepository.findByProjectId(projectId, pageable), mapper::toResponse);
  }

  @Override
  public ProjectMembershipResponse add(UUID projectId, ProjectMemberAddRequest request) {
    authorization.requireAuthorized(
        "project.membership.manage", RESOURCE_TYPE, null, null, projectId);
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);

    if (project.getCreatorUserId().equals(request.userId())) {
      throw new ConflictException("Le créateur est déjà rattaché au projet.");
    }

    ProjectMembership membership =
        membershipRepository
            .findByProjectIdAndUserId(projectId, request.userId())
            .orElseGet(
                () -> {
                  ProjectMembership created = new ProjectMembership();
                  created.setProjectId(projectId);
                  created.setUserId(request.userId());
                  created.setCreatedBy(actor);
                  return created;
                });

    if (membership.getId() != null && membership.getStatus() == MembershipStatus.ACTIVE) {
      throw new ConflictException("L'utilisateur est déjà membre actif du projet.");
    }

    membership.setStatus(MembershipStatus.ACTIVE);
    membership.setRole(request.role());
    membership.setUpdatedBy(actor);
    ProjectMembership saved = membershipRepository.save(membership);
    publish(actor, AuditAction.ASSIGN, project, saved, Map.of("userId", saved.getUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  public ProjectMembershipResponse update(
      UUID projectId, UUID membershipId, ProjectMembershipUpdateRequest request) {
    authorization.requireAuthorized(
        "project.membership.manage", RESOURCE_TYPE, membershipId.toString(), null, projectId);
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);
    ProjectMembership membership = requireMembership(projectId, membershipId);
    requireNotCreator(project, membership, "modifié");

    membership.setRole(request.role());
    membership.setStatus(request.status());
    membership.setUpdatedBy(actor);
    ProjectMembership saved = membershipRepository.save(membership);
    publish(actor, AuditAction.UPDATE, project, saved, Map.of("userId", saved.getUserId()));
    return mapper.toResponse(saved);
  }

  @Override
  public void remove(UUID projectId, UUID membershipId) {
    authorization.requireAuthorized(
        "project.membership.manage", RESOURCE_TYPE, membershipId.toString(), null, projectId);
    Project project = authorization.requireProject(projectId);
    String actor = authorization.actorId();
    authorization.requireCreator(project, actor);
    ProjectMembership membership = requireMembership(projectId, membershipId);
    requireNotCreator(project, membership, "retiré");

    membership.setStatus(MembershipStatus.REMOVED);
    membership.setUpdatedBy(actor);
    ProjectMembership saved = membershipRepository.save(membership);
    publish(actor, AuditAction.UNASSIGN, project, saved, Map.of("userId", saved.getUserId()));
  }

  /** Journalise le changement d'adhésion projet (CON-005, PMS §11). */
  private void publish(
      String actor,
      AuditAction action,
      Project project,
      ProjectMembership membership,
      Map<String, Object> summary) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "PROJECT_MEMBERSHIP",
            membership.getId() == null ? null : membership.getId().toString(),
            project.getOrganizationId(),
            project.getId(),
            summary));
  }

  private ProjectMembership requireMembership(UUID projectId, UUID membershipId) {
    return membershipRepository
        .findByIdAndProjectId(membershipId, projectId)
        .orElseThrow(() -> new ResourceNotFoundException("Adhésion projet introuvable."));
  }

  private void requireNotCreator(Project project, ProjectMembership membership, String action) {
    if (project.getCreatorUserId().equals(membership.getUserId())) {
      throw new BusinessRuleViolationException(
          "Le créateur du projet ne peut pas être " + action + ".");
    }
  }
}
