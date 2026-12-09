package fr.ece.project_management_service.execution.dtos.response;

import fr.ece.project_management_service.enums.ExecutionStatus;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Avancement d'une activité (PMS-EXEC-003).
 *
 * <p>{@code ownProgress} est la progression <strong>réelle</strong> enregistrée pour l'activité
 * elle-même (dernière mise à jour d'exécution). {@code progress} est la progression
 * <strong>effective</strong> : identique à {@code ownProgress} pour une feuille, et <strong>
 * calculée</strong> à partir des enfants pour une activité parente (règle hybride isolée derrière
 * {@code ProgressStrategy}, OQ-009).
 *
 * @param workItemId activité concernée
 * @param name libellé de l'activité
 * @param parentId activité parente (nullable)
 * @param ownProgress progression réelle propre (nullable si aucune mise à jour)
 * @param progress progression effective (propre ou calculée pour un parent)
 * @param status statut d'exécution courant (nullable si aucune mise à jour)
 * @param hasChildren vrai si l'activité possède des sous-éléments
 */
public record ProgressResponse(
    UUID workItemId,
    String name,
    UUID parentId,
    BigDecimal ownProgress,
    BigDecimal progress,
    ExecutionStatus status,
    boolean hasChildren) {}
