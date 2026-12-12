package fr.ece.project_management_service.execution.services;

import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de calcul des écarts planification/exécution.
 *
 * <p>Compare les données planifiées ({@code wbs}) aux données réelles d'exécution. Contrat
 * inter-modules consommé par {@code reporting}.
 */
public interface VarianceService {

  /** Écarts dates/durée de toutes les activités d'un projet. */
  List<VarianceResponse> variances(UUID projectId);
}
