package fr.ece.project_management_service.execution.controllers.api;

import fr.ece.project_management_service.execution.dtos.response.ProgressResponse;
import fr.ece.project_management_service.execution.services.ProgressService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API REST de l'avancement effectif des activités — PMS-EXEC-003. */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/progress",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class ProgressRestController {

  private final ProgressService progressService;

  public ProgressRestController(ProgressService progressService) {
    this.progressService = progressService;
  }

  @GetMapping
  public List<ProgressResponse> progress(@PathVariable UUID projectId) {
    return progressService.projectProgress(projectId);
  }
}
