package fr.ece.project_management_service.ressource.repository;

import fr.ece.project_management_service.ressource.entities.ResourceAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux affectations de ressources (PMS-RES-002). */
public interface ResourceAssignmentRepository extends JpaRepository<ResourceAssignment, UUID> {

  Optional<ResourceAssignment> findByIdAndDeletedAtIsNull(UUID id);

  Page<ResourceAssignment> findByResourceIdAndDeletedAtIsNull(UUID resourceId, Pageable pageable);

  /** Toutes les affectations actives d'une ressource (détection de charge) — PMS-RES-004. */
  List<ResourceAssignment> findByResourceIdAndDeletedAtIsNull(UUID resourceId);

  boolean existsByResourceIdAndDeletedAtIsNull(UUID resourceId);

  boolean existsByWorkItemIdAndDeletedAtIsNull(UUID workItemId);
}
