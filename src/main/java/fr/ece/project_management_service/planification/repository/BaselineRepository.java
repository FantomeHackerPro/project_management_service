package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.planification.entities.Baseline;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux baselines de planification (PMS-PLAN-010). */
public interface BaselineRepository extends JpaRepository<Baseline, UUID> {

  Optional<Baseline> findByIdAndDeletedAtIsNull(UUID id);

  Page<Baseline> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  boolean existsByProjectIdAndVersionLabelAndDeletedAtIsNull(UUID projectId, String versionLabel);
}
