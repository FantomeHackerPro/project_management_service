package fr.ece.project_management_service.projet.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.integration.authorization.AuthorizationService;
import fr.ece.project_management_service.projet.entities.Project;
import fr.ece.project_management_service.projet.repository.ProjectMembershipRepository;
import fr.ece.project_management_service.projet.repository.ProjectRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Règles d'autorisation locale du module {@code projet} (SEC-016/017, PMS-PRJ-007). */
@ExtendWith(MockitoExtension.class)
class ProjectAuthorizationTest {

  @Mock private ProjectRepository projectRepository;
  @Mock private ProjectMembershipRepository membershipRepository;
  @Mock private CurrentActor currentActor;
  @Mock private AuthorizationService authorizationService;

  private ProjectAuthorization authorization;
  private UUID projectId;
  private Project project;

  @BeforeEach
  void setUp() {
    authorization =
        new ProjectAuthorization(
            projectRepository, membershipRepository, currentActor, authorizationService);
    projectId = UUID.randomUUID();
    project = new Project();
    project.setId(projectId);
    project.setCreatorUserId("alice");
  }

  @Test
  void requireProjectThrows404WhenAbsent() {
    when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authorization.requireProject(projectId))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void requireViewableAllowsCreator() {
    assertThatCode(() -> authorization.requireViewable(project, "alice"))
        .doesNotThrowAnyException();
  }

  @Test
  void requireViewableAllowsActiveMember() {
    when(membershipRepository.existsByProjectIdAndUserIdAndStatus(
            projectId, "bob", MembershipStatus.ACTIVE))
        .thenReturn(true);

    assertThatCode(() -> authorization.requireViewable(project, "bob")).doesNotThrowAnyException();
  }

  @Test
  void requireViewableRejectsOutsider() {
    when(membershipRepository.existsByProjectIdAndUserIdAndStatus(
            projectId, "bob", MembershipStatus.ACTIVE))
        .thenReturn(false);

    assertThatThrownBy(() -> authorization.requireViewable(project, "bob"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void requireCreatorAllowsCreator() {
    assertThatCode(() -> authorization.requireCreator(project, "alice")).doesNotThrowAnyException();
  }

  @Test
  void requireCreatorRejectsNonCreator() {
    assertThatThrownBy(() -> authorization.requireCreator(project, "bob"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void isActiveMemberDelegatesToRepository() {
    when(membershipRepository.existsByProjectIdAndUserIdAndStatus(
            projectId, "bob", MembershipStatus.ACTIVE))
        .thenReturn(true);

    assertThat(authorization.isActiveMember(projectId, "bob")).isTrue();
  }

  @Test
  void requireAuthorizedDelegatesToChainWithProjectContext() {
    authorization.requireAuthorized(
        "project.read", "PROJECT", projectId.toString(), null, projectId);

    verify(authorizationService)
        .requirePermission(
            "project.read", "PROJECT", projectId.toString(), null, projectId, Map.of());
  }

  @Test
  void requireAuthorizedPropagatesChainDenial() {
    doThrow(new AccessDeniedException("refus"))
        .when(authorizationService)
        .requirePermission(anyString(), anyString(), any(), any(), any(), any());

    assertThatThrownBy(
            () ->
                authorization.requireAuthorized("project.create", "PROJECT", null, projectId, null))
        .isInstanceOf(AccessDeniedException.class);
  }
}
