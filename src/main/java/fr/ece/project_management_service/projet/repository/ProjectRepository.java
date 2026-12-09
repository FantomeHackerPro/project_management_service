package fr.ece.project_management_service.projet.repository;

import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.projet.entities.Project;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Accès aux projets (module {@code projet}).
 *
 * <p>Les lectures excluent les enregistrements supprimés logiquement ({@code deleted_at}) et
 * cloisonnent le périmètre : un projet n'est visible que par son créateur ou l'un de ses membres
 * actifs (SEC-016/017).
 */
public interface ProjectRepository extends JpaRepository<Project, UUID> {

  Optional<Project> findByIdAndDeletedAtIsNull(UUID id);

  /**
   * Projets visibles par un acteur : ceux dont il est le créateur ou un membre actif.
   *
   * <p>Aucune jointure interservices : la relation créateur/membre repose uniquement sur les
   * colonnes d'identifiants externes du PMS (PMS §9).
   */
  @Query(
      """
      select p from Project p
      where p.deletedAt is null
        and (p.creatorUserId = :userId
             or exists (select m.id from ProjectMembership m
                        where m.projectId = p.id
                          and m.userId = :userId
                          and m.status = :activeStatus))
      """)
  Page<Project> findVisibleToActor(
      @Param("userId") String userId,
      @Param("activeStatus") MembershipStatus activeStatus,
      Pageable pageable);
}
