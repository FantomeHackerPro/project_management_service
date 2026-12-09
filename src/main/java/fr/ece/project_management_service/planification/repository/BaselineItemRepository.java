package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.planification.entities.BaselineItem;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux données figées des baselines (PMS-PLAN-010). */
public interface BaselineItemRepository extends JpaRepository<BaselineItem, UUID> {

  Page<BaselineItem> findByBaselineIdAndDeletedAtIsNull(UUID baselineId, Pageable pageable);

  long countByBaselineIdAndDeletedAtIsNull(UUID baselineId);
}
