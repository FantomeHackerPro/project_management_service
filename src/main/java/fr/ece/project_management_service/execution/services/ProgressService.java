package fr.ece.project_management_service.execution.services;

import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de calcul d'avancement.
 *
 * <p>Expose l'avancement <strong>effectif</strong> de chaque activité du projet, y compris les
 * activités parentes dont la progression est calculée (règle hybride derrière {@code
 * ProgressStrategy}). Contrat inter-modules consommé par {@code reporting}.
 */
public interface ProgressService {

  /** Avancement de toutes les activités d'un projet. */
  List<ProgressResponse> projectProgress(UUID projectId);
}
