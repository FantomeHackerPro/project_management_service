package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.planification.entities.Calendar;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux calendriers projet/équipe/ressource (PMS-PLAN-004). */
public interface CalendarRepository extends JpaRepository<Calendar, UUID> {

  Optional<Calendar> findByIdAndDeletedAtIsNull(UUID id);

  Page<Calendar> findByProjectIdAndDeletedAtIsNull(UUID projectId, Pageable pageable);
}
