package fr.ece.project_management_service.ressource.services;

import fr.ece.project_management_service.ressource.dtos.response.LoadConflictResponse;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de détection des conflits de charge (PMS-RES-004/005).
 *
 * <p>Les formules exactes de charge/unités/capacité restent à valider (OQ-007) : l'implémentation
 * est donc isolée derrière cette interface <strong>remplaçable</strong>. La détection est
 * <strong>non destructive</strong> (aucune affectation n'est modifiée) et les pistes de résolution
 * sont explicables ; leur application reste soumise à validation explicite (PMS-RES-006).
 */
public interface LoadConflictService {

  /** Détecte les conflits de charge d'un projet et propose des pistes de résolution. */
  List<LoadConflictResponse> detect(UUID projectId);
}
