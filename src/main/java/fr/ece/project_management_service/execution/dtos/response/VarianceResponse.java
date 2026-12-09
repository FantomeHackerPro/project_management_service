package fr.ece.project_management_service.execution.dtos.response;

import fr.ece.project_management_service.enums.ExecutionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Écart planifié/réel d'une activité (PMS-EXEC-005).
 *
 * <p>Compare les dates <strong>planifiées</strong> (module {@code wbs}) aux dates <strong>réelles
 * </strong> de la dernière mise à jour d'exécution. Les écarts sont exprimés en
 * <strong>jours</strong> (valeur positive = en retard / plus long que prévu). Les écarts de coûts
 * sont couverts par le module {@code finance} (endpoint {@code /budget-vs-actual}).
 *
 * @param workItemId activité concernée
 * @param workItemName libellé de l'activité
 * @param plannedStart début planifié
 * @param plannedEnd fin planifiée
 * @param actualStart début réel (dernière mise à jour)
 * @param actualEnd fin réelle (dernière mise à jour)
 * @param startVarianceDays écart de début en jours (réel − planifié)
 * @param endVarianceDays écart de fin en jours (réel − planifié)
 * @param durationVarianceDays écart de durée en jours (réelle − planifiée)
 * @param status statut d'exécution courant (nullable si aucune mise à jour)
 * @param progress progression réelle courante (nullable si aucune mise à jour)
 */
public record VarianceResponse(
    UUID workItemId,
    String workItemName,
    Instant plannedStart,
    Instant plannedEnd,
    Instant actualStart,
    Instant actualEnd,
    Long startVarianceDays,
    Long endVarianceDays,
    Long durationVarianceDays,
    ExecutionStatus status,
    BigDecimal progress) {}
