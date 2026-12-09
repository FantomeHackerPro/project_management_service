package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.enums.DependencyType;
import fr.ece.project_management_service.planification.entities.Dependency;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux dépendances d'activités (PMS-PLAN-002/003). */
public interface DependencyRepository extends JpaRepository<Dependency, UUID> {

  Optional<Dependency> findByIdAndDeletedAtIsNull(UUID id);

  Page<Dependency> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Toutes les dépendances actives d'un projet (détection de cycle, recalcul) — CON-004. */
  List<Dependency> findByProjectIdAndDeletedAtIsNull(UUID projectId);

  boolean existsByPredecessorIdAndSuccessorIdAndTypeAndDeletedAtIsNull(
      UUID predecessorId, UUID successorId, DependencyType type);
}
