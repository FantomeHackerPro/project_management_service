package fr.ece.project_management_service.organisation.repository;

import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.organisation.entities.Organization;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Accès aux organisations (module {@code organisation}).
 *
 * <p>Les lectures excluent les enregistrements supprimés logiquement ({@code deleted_at}) et
 * cloisonnent le périmètre : une organisation n'est visible que par son Owner ou l'un de ses
 * membres actifs (SEC-016/017).
 */
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

  Optional<Organization> findByIdAndDeletedAtIsNull(UUID id);

  /**
   * Organisations visibles par un acteur : celles dont il est Owner ou membre actif.
   *
   * <p>Aucune jointure interservices : la relation Owner/membre repose uniquement sur les colonnes
   * d'identifiants externes du PMS (PMS §9).
   */
  @Query(
      """
      select o from Organization o
      where o.deletedAt is null
        and (o.ownerUserId = :userId
             or exists (select m.id from OrganizationMembership m
                        where m.organizationId = o.id
                          and m.userId = :userId
                          and m.status = :activeStatus))
      """)
  Page<Organization> findVisibleToActor(
      @Param("userId") String userId,
      @Param("activeStatus") MembershipStatus activeStatus,
      Pageable pageable);
}
