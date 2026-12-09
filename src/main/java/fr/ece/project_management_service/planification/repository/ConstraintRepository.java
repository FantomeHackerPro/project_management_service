package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.planification.entities.Constraint;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux contraintes de dates (PMS-PLAN-006). */
public interface ConstraintRepository extends JpaRepository<Constraint, UUID> {

  Optional<Constraint> findByIdAndDeletedAtIsNull(UUID id);

  Page<Constraint> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Toutes les contraintes actives d'un projet (recalcul) — PMS-PLAN-006. */
  List<Constraint> findByProjectIdAndDeletedAtIsNull(UUID projectId);

  boolean existsByWorkItemIdAndDeletedAtIsNull(UUID workItemId);
}
