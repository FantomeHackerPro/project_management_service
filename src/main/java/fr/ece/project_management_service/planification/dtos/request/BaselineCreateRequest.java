package fr.ece.project_management_service.planification.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Création d'une baseline (PMS-PLAN-010). La baseline fige l'état planifié courant des activités ;
 * {@code referenceDate} est facultative (défaut : instant de création).
 */
public record BaselineCreateRequest(
    @NotBlank(message = "Le libellé de version est obligatoire.")
        @Size(max = 64, message = "Le libellé de version est trop long.")
        String versionLabel,
    Instant referenceDate) {}
