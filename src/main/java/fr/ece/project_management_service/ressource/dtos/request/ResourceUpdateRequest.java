package fr.ece.project_management_service.ressource.dtos.request;

import fr.ece.project_management_service.enums.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/** Mise à jour d'une ressource (PMS-RES-001). Le périmètre projet n'est pas modifiable. */
public record ResourceUpdateRequest(
    @NotNull(message = "Le type de ressource est obligatoire.") ResourceType type,
    @NotBlank(message = "Le nom de la ressource est obligatoire.")
        @Size(max = 200, message = "Le nom ne peut dépasser 200 caractères.")
        String name,
    BigDecimal capacity,
    Map<String, Object> availability,
    BigDecimal cost,
    UUID calendarId) {}
