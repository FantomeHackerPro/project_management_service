package fr.ece.project_management_service.projet.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

/** Règles métier du provider de projet (PMS-PRJ-001..005). */
@ExtendWith(MockitoExtension.class)
class ProjectServiceProviderTest {

  @Mock private ProjectRepository projectRepository;
  @Mock private OrganizationService organizationService;
  @Mock private ProjectAuthorization authorization;
  @Mock private ProjectMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ProjectServiceProvider provider;
  private UUID projectId;
  private UUID organizationId;
  private Project project;

  @BeforeEach
  void setUp() {
    provider =
        new ProjectServiceProvider(
            projectRepository, organizationService, authorization, mapper, auditPublisher);
    organizationId = UUID.randomUUID();
    projectId = UUID.randomUUID();
    project = new Project();
    project.setId(projectId);
    project.setOrganizationId(organizationId);
    project.setCreatorUserId("alice");
    project.setName("Alpha");
    project.setStatus(ProjectStatus.ACTIVE);
  }

  private ProjectResponse response() {
    return new ProjectResponse(
        projectId, organizationId, "alice", "P", "d", ProjectStatus.ACTIVE, null, null, null, null);
  }

  @Test
  void createRejectsActorOutsideOrganization() {
    when(authorization.actorId()).thenReturn("bob");
    when(organizationService.isOwner(organizationId, "bob")).thenReturn(false);
    when(organizationService.isActiveMember(organizationId, "bob")).thenReturn(false);

    ProjectCreateRequest request = new ProjectCreateRequest(organizationId, "P", "d", null, null);

    assertThatThrownBy(() -> provider.create(request)).isInstanceOf(AccessDeniedException.class);
    verify(projectRepository, never()).save(any());
  }

  @Test
  void createAssignsActorAsCreatorWhenOrganizationOwner() {
    when(authorization.actorId()).thenReturn("alice");
    when(organizationService.isOwner(organizationId, "alice")).thenReturn(true);
    when(projectRepository.save(any(Project.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Project.class))).thenReturn(response());

    provider.create(new ProjectCreateRequest(organizationId, "P", "d", null, null));

    ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
    verify(projectRepository).save(captor.capture());
    assertThat(captor.getValue().getCreatorUserId()).isEqualTo("alice");
    assertThat(captor.getValue().getStatus()).isEqualTo(ProjectStatus.ACTIVE);
    assertThat(captor.getValue().getCreatedBy()).isEqualTo("alice");
  }

  @Test
  void createAssignsActorAsCreatorWhenActiveOrganizationMember() {
    when(authorization.actorId()).thenReturn("bob");
    when(organizationService.isOwner(organizationId, "bob")).thenReturn(false);
    when(organizationService.isActiveMember(organizationId, "bob")).thenReturn(true);
    when(projectRepository.save(any(Project.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Project.class))).thenReturn(response());

    provider.create(new ProjectCreateRequest(organizationId, "P", "d", null, null));

    ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
    verify(projectRepository).save(captor.capture());
    assertThat(captor.getValue().getCreatorUserId()).isEqualTo("bob");
  }

  @Test
  void createRejectsInvalidDateRange() {
    when(authorization.actorId()).thenReturn("alice");
    when(organizationService.isOwner(organizationId, "alice")).thenReturn(true);

    ProjectCreateRequest request =
        new ProjectCreateRequest(
            organizationId, "P", "d", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1));

    assertThatThrownBy(() -> provider.create(request))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(projectRepository, never()).save(any());
  }

  @Test
  void getEnforcesViewability() {
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("bob");
    when(mapper.toResponse(project)).thenReturn(response());

    provider.get(projectId);

    verify(authorization).requireViewable(project, "bob");
  }

  @Test
  void updateRequiresCreator() {
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("bob");
    doThrow(new AccessDeniedException("refus")).when(authorization).requireCreator(project, "bob");

    ProjectUpdateRequest request =
        new ProjectUpdateRequest("P", "d", ProjectStatus.ACTIVE, null, null);

    assertThatThrownBy(() -> provider.update(projectId, request))
        .isInstanceOf(AccessDeniedException.class);
    verify(projectRepository, never()).save(any());
  }

  @Test
  void archiveSetsStatusArchived() {
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("alice");
    when(projectRepository.save(any(Project.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Project.class))).thenReturn(response());

    provider.archive(projectId);

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.ARCHIVED);
  }

  @Test
  void restoreSetsStatusActive() {
    project.setStatus(ProjectStatus.ARCHIVED);
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("alice");
    when(projectRepository.save(any(Project.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Project.class))).thenReturn(response());

    provider.restore(projectId);

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.ACTIVE);
  }

  @Test
  void deleteSoftDeletesProject() {
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("alice");
    when(projectRepository.save(any(Project.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId);

    assertThat(project.getDeletedAt()).isNotNull();
  }

  @Test
  void listVisibleMapsPage() {
    when(authorization.actorId()).thenReturn("alice");
    when(projectRepository.findVisibleToActor(
            eq("alice"), eq(MembershipStatus.ACTIVE), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(project)));
    when(mapper.toResponse(project)).thenReturn(response());

    PageResponse<ProjectResponse> page = provider.listVisible(0, 20, null);

    assertThat(page.content()).containsExactly(response());
  }

  @Test
  void isCreatorIsTrueOnlyForCreator() {
    when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(Optional.of(project));

    assertThat(provider.isCreator(projectId, "alice")).isTrue();
    assertThat(provider.isCreator(projectId, "bob")).isFalse();
  }

  @Test
  void isAccessibleDelegatesToMembershipForNonCreator() {
    when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(Optional.of(project));
    when(authorization.isActiveMember(projectId, "bob")).thenReturn(true);

    assertThat(provider.isAccessible(projectId, "bob")).isTrue();
  }
}
