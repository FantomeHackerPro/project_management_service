package fr.ece.project_management_service.ressource.repository;

import fr.ece.project_management_service.ressource.entities.Resource;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux ressources de projet (PMS-RES-001). */
public interface ResourceRepository extends JpaRepository<Resource, UUID> {

  Optional<Resource> findByIdAndDeletedAtIsNull(UUID id);

  Page<Resource> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);

  /** Toutes les ressources actives d'un projet (détection de charge) — PMS-RES-004. */
  List<Resource> findByProjectIdAndDeletedAtIsNull(UUID projectId);

  boolean existsByCalendarIdAndDeletedAtIsNull(UUID calendarId);
}
