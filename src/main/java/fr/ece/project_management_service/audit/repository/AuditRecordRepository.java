package fr.ece.project_management_service.audit.repository;

import fr.ece.project_management_service.audit.entities.AuditRecord;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès en lecture/écriture à la piste d'audit (module {@code audit}).
 *
 * <p>Seul le module {@code audit} accède à ce repository : les autres modules publient via {@code
 * AuditEventPublisher} (ARC-012).
 */
public interface AuditRecordRepository extends JpaRepository<AuditRecord, UUID> {

  Page<AuditRecord> findByProjectId(UUID projectId, Pageable pageable);
}
