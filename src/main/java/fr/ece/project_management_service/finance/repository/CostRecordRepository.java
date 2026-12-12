package fr.ece.project_management_service.finance.repository;

import fr.ece.project_management_service.finance.entities.CostRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux coûts planifiés/réalisés d'un projet. */
public interface CostRecordRepository extends JpaRepository<CostRecord, UUID> {

  Optional<CostRecord> findByIdAndDeletedAtIsNull(UUID id);

  Page<CostRecord> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Tous les coûts actifs d'un projet (agrégation). */
  List<CostRecord> findByProjectIdAndDeletedAtIsNull(UUID projectId);
}
