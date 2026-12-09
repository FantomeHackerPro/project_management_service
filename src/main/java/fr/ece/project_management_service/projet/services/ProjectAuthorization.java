package fr.ece.project_management_service.projet.services;

import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.projet.entities.Project;
import fr.ece.project_management_service.projet.repository.ProjectMembershipRepository;
import fr.ece.project_management_service.projet.repository.ProjectRepository;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Garde d'autorisation locale du module {@code projet} (SEC-016/017, CON-003, PMS-PRJ-007).
 *
 * <p>Elle centralise les contrôles d'accès à un projet : existence (404), visibilité (créateur ou
 * membre actif) et opérations réservées au créateur (Owner). Tout refus lève {@link
 * AccessDeniedException} (fail closed → 403).
 *
 * <p><strong>OQ-001</strong> : la matrice exacte des permissions et des opérations Owner-only est
 * un point ouvert. Le modèle ne prévoyant <strong>aucune table de permissions projet</strong>
 * (DB_MODEL.md), le défaut retenu est <strong>côté créateur uniquement</strong>, remplaçable : le
 * module {@code integration} déléguera à terme les décisions au Security Service.
 */
@Component
public class ProjectAuthorization {

  private final ProjectRepository projectRepository;
  private final ProjectMembershipRepository membershipRepository;
  private final CurrentActor currentActor;

  public ProjectAuthorization(
      ProjectRepository projectRepository,
      ProjectMembershipRepository membershipRepository,
      CurrentActor currentActor) {
    this.projectRepository = projectRepository;
    this.membershipRepository = membershipRepository;
    this.currentActor = currentActor;
  }

  /** Identifiant de l'acteur authentifié (claim {@code sub}). */
  public String actorId() {
    return currentActor.userId();
  }

  /** Charge un projet non supprimé ou lève 404 (sans révéler son existence à un tiers). */
  public Project requireProject(UUID projectId) {
    return projectRepository
        .findByIdAndDeletedAtIsNull(projectId)
        .orElseThrow(() -> new ResourceNotFoundException("Projet introuvable."));
  }

  /** L'utilisateur est-il le créateur (Owner) du projet ? */
  public boolean isCreator(Project project, String userId) {
    return project.getCreatorUserId().equals(userId);
  }

  /** L'utilisateur dispose-t-il d'une adhésion projet active ? */
  public boolean isActiveMember(UUID projectId, String userId) {
    return membershipRepository.existsByProjectIdAndUserIdAndStatus(
        projectId, userId, MembershipStatus.ACTIVE);
  }

  /** Exige que l'acteur puisse consulter le projet (créateur ou membre actif). */
  public void requireViewable(Project project, String userId) {
    if (!isCreator(project, userId) && !isActiveMember(project.getId(), userId)) {
      throw new AccessDeniedException("Accès refusé à ce projet.");
    }
  }

  /**
   * Exige que l'acteur soit le créateur du projet (opération structurelle non délégable — CON-003,
   * PMS-PRJ-007). L'accès Owner créateur reste préservé malgré toute délégation.
   */
  public void requireCreator(Project project, String userId) {
    if (!isCreator(project, userId)) {
      throw new AccessDeniedException("Opération réservée au créateur du projet.");
    }
  }
}
