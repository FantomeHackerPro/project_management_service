package fr.ece.project_management_service.planification.services;

import fr.ece.project_management_service.planification.dtos.response.SchedulingResultResponse;
import java.util.UUID;

/**
 * Contrat de recalcul des dates de planification.
 *
 * <p>S'appuie sur une {@code SchedulingStrategy} remplaçable (algorithmes non figés) pour
 * recalculer les dates des activités et le <strong>chemin critique</strong> d'un projet, puis
 * persister les dates modifiées.
 */
public interface SchedulingService {

  /** Recalcule les dates des activités d'un projet et renvoie le résultat. */
  SchedulingResultResponse recalculate(UUID projectId);
}
