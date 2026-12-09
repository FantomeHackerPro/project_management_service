package fr.ece.project_management_service.ressource.repository;

import fr.ece.project_management_service.ressource.entities.OverloadException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux exceptions de surcharge confirmées (PMS-RES-006). */
public interface OverloadExceptionRepository extends JpaRepository<OverloadException, UUID> {

  Optional<OverloadException> findByIdAndDeletedAtIsNull(UUID id);

  Page<OverloadException> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);
}
