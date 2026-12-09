package fr.ece.project_management_service.planification.repository;

import fr.ece.project_management_service.planification.entities.CalendarException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux exceptions de calendrier (PMS-PLAN-005). */
public interface CalendarExceptionRepository extends JpaRepository<CalendarException, UUID> {

  Optional<CalendarException> findByIdAndDeletedAtIsNull(UUID id);

  Page<CalendarException> findByCalendarIdAndDeletedAtIsNull(UUID calendarId, Pageable pageable);

  boolean existsByCalendarIdAndDeletedAtIsNull(UUID calendarId);
}
