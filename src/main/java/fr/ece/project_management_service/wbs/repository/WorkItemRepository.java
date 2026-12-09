package fr.ece.project_management_service.wbs.repository;

import fr.ece.project_management_service.wbs.entities.WorkItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès aux éléments WBS (module {@code wbs}).
 *
 * <p>Toutes les lectures excluent les éléments supprimés logiquement ({@code deleted_at}, BP-027)
 * et sont bornées au projet : un élément d'un autre projet n'est jamais exposé (SEC-016/017).
 */
public interface WorkItemRepository extends JpaRepository<WorkItem, UUID> {

  Optional<WorkItem> findByIdAndDeletedAtIsNull(UUID id);

  /** Liste paginée des éléments d'un projet (tri par défaut appliqué par le provider). */
  Page<WorkItem> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Frères d'un élément : éléments d'un même parent (parent non nul), ordonnés par position. */
  List<WorkItem> findByProjectIdAndParentIdAndDeletedAtIsNullOrderBySortOrderAsc(
      UUID projectId, UUID parentId);

  /** Racines d'un projet ({@code parent_id IS NULL}), ordonnées par position. */
  List<WorkItem> findByProjectIdAndParentIdIsNullAndDeletedAtIsNullOrderBySortOrderAsc(
      UUID projectId);

  /** Existe-t-il des enfants non supprimés sous un élément ? (garde de suppression). */
  boolean existsByProjectIdAndParentIdAndDeletedAtIsNull(UUID projectId, UUID parentId);
}
