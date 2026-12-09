package fr.ece.project_management_service.execution.services;

import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de calcul des écarts planification/exécution (PMS-EXEC-005).
 *
 * <p>Compare les données planifiées ({@code wbs}) aux données réelles d'exécution. Contrat
 * inter-modules consommé par {@code reporting} (ARC-012).
 */
public interface VarianceService {

  /** Écarts dates/durée de toutes les activités d'un projet (PMS-EXEC-005). */
  List<VarianceResponse> variances(UUID projectId);
}
