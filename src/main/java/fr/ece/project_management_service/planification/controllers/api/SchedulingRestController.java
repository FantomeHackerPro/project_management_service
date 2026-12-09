package fr.ece.project_management_service.planification.controllers.api;

import fr.ece.project_management_service.planification.dtos.response.SchedulingResultResponse;
import fr.ece.project_management_service.planification.services.SchedulingService;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API REST du recalcul de planification (PMS-PLAN-007/009). */
@RestController
@RequestMapping(
    path = "/api/v1/projects/{projectId}/scheduling",
    produces = MediaType.APPLICATION_JSON_VALUE)
public class SchedulingRestController {

  private final SchedulingService schedulingService;

  public SchedulingRestController(SchedulingService schedulingService) {
    this.schedulingService = schedulingService;
  }

  /** Recalcule les dates des activités du projet et renvoie le chemin critique. */
  @PostMapping("/recalculate")
  public SchedulingResultResponse recalculate(@PathVariable UUID projectId) {
    return schedulingService.recalculate(projectId);
  }
}
