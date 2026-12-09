package fr.ece.project_management_service.projet.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Création d'un projet au sein d'une organisation (PMS-PRJ-001).
 *
 * <p>Le créateur (Owner) est l'acteur authentifié, jamais fourni par le client (anti-IDOR).
 */
public record ProjectCreateRequest(
    @NotNull(message = "L'organisation de rattachement est obligatoire.") UUID organizationId,
    @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 200, message = "Le nom est trop long.")
        String name,
    @Size(max = 10000, message = "La description est trop longue.") String description,
    LocalDate startDate,
    LocalDate endDate) {}
