package fr.ece.project_management_service.wbs.dtos.request;

import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/** Modification des attributs d'un élément WBS (PMS-WBS-002). Le parent n'est pas modifié ici. */
public record WorkItemUpdateRequest(
    @NotNull(message = "Le type d'élément WBS est obligatoire.") WorkItemType type,
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @Size(max = 10000, message = "La description est trop longue.") String description,
    @PositiveOrZero(message = "La durée ne peut pas être négative.") BigDecimal duration,
    Instant plannedStart,
    Instant plannedEnd,
    @NotNull(message = "Le statut est obligatoire.") WorkItemStatus status) {}
