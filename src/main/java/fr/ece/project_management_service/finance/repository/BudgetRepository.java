package fr.ece.project_management_service.finance.repository;

import fr.ece.project_management_service.finance.entities.Budget;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux enveloppes budgétaires d'un projet (PMS-FIN-001). */
public interface BudgetRepository extends JpaRepository<Budget, UUID> {

  Optional<Budget> findByIdAndDeletedAtIsNull(UUID id);

  Page<Budget> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Tous les budgets actifs d'un projet (calcul d'écart — PMS-FIN-004). */
  List<Budget> findByProjectIdAndDeletedAtIsNull(UUID projectId);
}
