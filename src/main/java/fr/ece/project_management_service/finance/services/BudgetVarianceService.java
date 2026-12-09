package fr.ece.project_management_service.finance.services;

import fr.ece.project_management_service.finance.dtos.response.BudgetVarianceResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de comparaison budget prévu / consommation réelle (PMS-FIN-004/005).
 *
 * <p>La règle d'écart exacte reste à valider (OQ-008) : l'implémentation est isolée derrière cette
 * interface <strong>remplaçable</strong>. Le calcul est en <strong>lecture seule</strong> : aucune
 * donnée n'est modifiée.
 */
public interface BudgetVarianceService {

  /** Calcule, par devise, l'écart entre budget prévu et consommation réelle d'un projet. */
  List<BudgetVarianceResponse> computeVariance(UUID projectId);
}
