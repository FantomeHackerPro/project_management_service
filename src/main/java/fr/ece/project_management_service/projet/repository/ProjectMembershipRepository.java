package fr.ece.project_management_service.projet.repository;

import fr.ece.project_management_service.enums.MembershipStatus;
import fr.ece.project_management_service.projet.entities.ProjectMembership;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux adhésions projet (module {@code projet}). */
public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, UUID> {

  Optional<ProjectMembership> findByIdAndProjectId(UUID id, UUID projectId);

  Optional<ProjectMembership> findByProjectIdAndUserId(UUID projectId, String userId);

  Page<ProjectMembership> findByProjectId(UUID projectId, Pageable pageable);

  boolean existsByProjectIdAndUserIdAndStatus(
      UUID projectId, String userId, MembershipStatus status);
}
