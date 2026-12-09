package fr.ece.project_management_service.projet.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.common.exception.ConflictException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.projet.dtos.request.ProjectMemberAddRequest;
import fr.ece.project_management_service.projet.dtos.request.ProjectMembershipUpdateRequest;
import fr.ece.project_management_service.projet.dtos.response.ProjectMembershipResponse;
import fr.ece.project_management_service.projet.entities.Project;
import fr.ece.project_management_service.projet.entities.ProjectMembership;
import fr.ece.project_management_service.projet.mapper.ProjectMembershipMapper;
import fr.ece.project_management_service.projet.repository.ProjectMembershipRepository;
import fr.ece.project_management_service.projet.services.ProjectAuthorization;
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

/** Règles métier du provider d'adhésion projet (PMS-PRJ-006). */
@ExtendWith(MockitoExtension.class)
class ProjectMembershipServiceProviderTest {

  @Mock private ProjectMembershipRepository membershipRepository;
  @Mock private ProjectAuthorization authorization;
  @Mock private ProjectMembershipMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private ProjectMembershipServiceProvider provider;
  private UUID projectId;
  private Project project;

  @BeforeEach
  void setUp() {
    provider =
        new ProjectMembershipServiceProvider(
            membershipRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
    project = new Project();
    project.setId(projectId);
    project.setCreatorUserId("alice");
    when(authorization.requireProject(projectId)).thenReturn(project);
    when(authorization.actorId()).thenReturn("alice");
  }

  private ProjectMembership membership(String userId, MembershipStatus status, String role) {
    ProjectMembership membership = new ProjectMembership();
    membership.setId(UUID.randomUUID());
    membership.setProjectId(projectId);
    membership.setUserId(userId);
    membership.setStatus(status);
    membership.setRole(role);
    return membership;
  }

  @Test
  void listEnforcesViewability() {
    ProjectMembership member = membership("bob", MembershipStatus.ACTIVE, "DEV");
    when(membershipRepository.findByProjectId(any(UUID.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(member)));
    ProjectMembershipResponse expected =
        new ProjectMembershipResponse(
            member.getId(), projectId, "bob", "DEV", MembershipStatus.ACTIVE, null, null);
    when(mapper.toResponse(member)).thenReturn(expected);

    PageResponse<ProjectMembershipResponse> page = provider.list(projectId, 0, 20, null);

    verify(authorization).requireViewable(project, "alice");
    assertThat(page.content()).containsExactly(expected);
  }

  @Test
  void addRejectsCreator() {
    assertThatThrownBy(() -> provider.add(projectId, new ProjectMemberAddRequest("alice", null)))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void addRejectsAlreadyActiveMember() {
    when(membershipRepository.findByProjectIdAndUserId(projectId, "bob"))
        .thenReturn(Optional.of(membership("bob", MembershipStatus.ACTIVE, null)));

    assertThatThrownBy(() -> provider.add(projectId, new ProjectMemberAddRequest("bob", null)))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void addCreatesActiveMemberWithRole() {
    when(membershipRepository.findByProjectIdAndUserId(projectId, "bob"))
        .thenReturn(Optional.empty());
    when(membershipRepository.save(any(ProjectMembership.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(ProjectMembership.class)))
        .thenReturn(
            new ProjectMembershipResponse(
                UUID.randomUUID(), projectId, "bob", "DEV", MembershipStatus.ACTIVE, null, null));

    provider.add(projectId, new ProjectMemberAddRequest("bob", "DEV"));

    ArgumentCaptor<ProjectMembership> captor = ArgumentCaptor.forClass(ProjectMembership.class);
    verify(membershipRepository).save(captor.capture());
    assertThat(captor.getValue().getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    assertThat(captor.getValue().getRole()).isEqualTo("DEV");
    assertThat(captor.getValue().getCreatedBy()).isEqualTo("alice");
  }

  @Test
  void updateRejectsCreatorMembership() {
    ProjectMembership owner = membership("alice", MembershipStatus.ACTIVE, null);
    when(membershipRepository.findByIdAndProjectId(owner.getId(), projectId))
        .thenReturn(Optional.of(owner));

    ProjectMembershipUpdateRequest request =
        new ProjectMembershipUpdateRequest("PM", MembershipStatus.SUSPENDED);

    assertThatThrownBy(() -> provider.update(projectId, owner.getId(), request))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void removeRejectsCreatorMembership() {
    ProjectMembership owner = membership("alice", MembershipStatus.ACTIVE, null);
    when(membershipRepository.findByIdAndProjectId(owner.getId(), projectId))
        .thenReturn(Optional.of(owner));

    assertThatThrownBy(() -> provider.remove(projectId, owner.getId()))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  void removeMarksMembershipAsRemoved() {
    ProjectMembership member = membership("bob", MembershipStatus.ACTIVE, null);
    when(membershipRepository.findByIdAndProjectId(member.getId(), projectId))
        .thenReturn(Optional.of(member));
    when(membershipRepository.save(any(ProjectMembership.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.remove(projectId, member.getId());

    ArgumentCaptor<ProjectMembership> captor = ArgumentCaptor.forClass(ProjectMembership.class);
    verify(membershipRepository).save(captor.capture());
    assertThat(captor.getValue().getStatus()).isEqualTo(MembershipStatus.REMOVED);
  }
}
