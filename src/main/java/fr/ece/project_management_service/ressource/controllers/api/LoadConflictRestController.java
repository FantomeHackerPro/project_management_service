package fr.ece.project_management_service.ressource.controllers.api;

import fr.ece.project_management_service.ressource.dtos.response.LoadConflictResponse;
import fr.ece.project_management_service.ressource.services.LoadConflictService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de détection des conflits de charge — PMS-RES-004/005.
 *
 * <p>Résultat calculé, en <strong>lecture seule</strong> : aucune affectation n'est modifiée. Les
 * pistes de résolution proposées doivent être validées explicitement (exception de surcharge —
 * PMS-RES-006).
 */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/resource-conflicts",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class LoadConflictRestController {

  private final LoadConflictService loadConflictService;

  public LoadConflictRestController(LoadConflictService loadConflictService) {
    this.loadConflictService = loadConflictService;
  }

  @GetMapping
  public List<LoadConflictResponse> detect(@PathVariable UUID projectId) {
    return loadConflictService.detect(projectId);
  }
}
