package fr.ece.project_management_service.wbs.dtos.request;

import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

/**
 * Déplacement/réordonnancement d'un élément WBS (PMS-WBS-001/005).
 *
 * @param parentId nouveau parent ({@code null} pour déplacer à la racine)
 * @param position position cible parmi les frères du nouveau parent ({@code null} = à la fin)
 */
public record WorkItemMoveRequest(
    UUID parentId,
    @PositiveOrZero(message = "La position ne peut pas être négative.") Integer position) {}
