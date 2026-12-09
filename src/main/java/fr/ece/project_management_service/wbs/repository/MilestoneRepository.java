package fr.ece.project_management_service.wbs.repository;

import fr.ece.project_management_service.wbs.entities.Milestone;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès aux jalons d'un projet (module {@code wbs}). Les lectures excluent les jalons supprimés
 * logiquement (BP-027).
 */
public interface MilestoneRepository extends JpaRepository<Milestone, UUID> {

  Optional<Milestone> findByIdAndDeletedAtIsNull(UUID id);

  Page<Milestone> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);
}
