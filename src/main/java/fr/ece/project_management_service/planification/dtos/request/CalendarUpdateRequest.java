package fr.ece.project_management_service.planification.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;

/** Mise à jour d'un calendrier (PMS-PLAN-004). La portée n'est pas modifiable. */
public record CalendarUpdateRequest(
    UUID scopeRefId,
    @NotBlank(message = "Le fuseau horaire est obligatoire.")
        @Size(max = 64, message = "Le fuseau horaire est trop long.")
        String timezone,
    Map<String, Object> workingRules) {}
