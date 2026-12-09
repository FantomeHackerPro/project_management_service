package fr.ece.project_management_service.execution.repository;

import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès à l'historique des mises à jour d'exécution (PMS-EXEC-004). */
public interface ExecutionUpdateRepository extends JpaRepository<ExecutionUpdate, UUID> {

  Optional<ExecutionUpdate> findByIdAndDeletedAtIsNull(UUID id);

  /** Mises à jour d'une activité, les plus récentes d'abord (historique — PMS-EXEC-004). */
  Page<ExecutionUpdate> findByWorkItemIdAndDeletedAtIsNull(UUID workItemId, Pageable pageable);

  /** Dernière mise à jour connue d'une activité (état d'exécution courant — PMS-EXEC-001). */
  Optional<ExecutionUpdate> findFirstByWorkItemIdAndDeletedAtIsNullOrderByCreatedAtDesc(
      UUID workItemId);

  /** Mises à jour d'un ensemble d'activités (périmètre projet — PMS-EXEC-005). */
  List<ExecutionUpdate> findByWorkItemIdInAndDeletedAtIsNull(Collection<UUID> workItemIds);

  /** Mises à jour paginées d'un ensemble d'activités (liste projet — PMS-EXEC-004). */
  Page<ExecutionUpdate> findByWorkItemIdInAndDeletedAtIsNull(
      Collection<UUID> workItemIds, Pageable pageable);
}
