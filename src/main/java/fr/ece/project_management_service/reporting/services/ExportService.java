package fr.ece.project_management_service.reporting.services;

import fr.ece.project_management_service.reporting.dtos.response.ExportedReport;
import fr.ece.project_management_service.reporting.export.ExportFormat;
import java.util.UUID;

/**
 * Contrat d'export des rapports (PMS-REP-004/005).
 *
 * <p>Formats retenus par défaut : CSV et JSON (OQ-010). Le partage externe est <strong>désactivé
 * par défaut</strong> ; toute demande de partage alors que le drapeau est inactif est refusée.
 */
public interface ExportService {

  /**
   * Exporte la vue de suivi d'un projet dans le format demandé.
   *
   * @param projectId projet dont l'acteur a l'accès
   * @param format format d'export ({@code CSV} par défaut si {@code null})
   * @param share demande de partage externe (refusée si désactivé — PMS-REP-005)
   */
  ExportedReport export(UUID projectId, ExportFormat format, boolean share);
}
