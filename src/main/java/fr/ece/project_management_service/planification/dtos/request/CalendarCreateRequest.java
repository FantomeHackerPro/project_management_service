package fr.ece.project_management_service.planification.dtos.request;

import fr.ece.project_management_service.enums.CalendarScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;

/** Création d'un calendrier (PMS-PLAN-004). */
public record CalendarCreateRequest(
    @NotNull(message = "La portée du calendrier est obligatoire.") CalendarScope scope,
    UUID scopeRefId,
    @NotBlank(message = "Le fuseau horaire est obligatoire.")
        @Size(max = 64, message = "Le fuseau horaire est trop long.")
        String timezone,
    Map<String, Object> workingRules) {}
