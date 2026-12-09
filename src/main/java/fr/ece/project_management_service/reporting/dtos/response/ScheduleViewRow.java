package fr.ece.project_management_service.reporting.dtos.response;

import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Ligne d'une vue de suivi planifié/réel d'une activité (PMS-REP-002).
 *
 * <p>Expose, sous une forme directement exploitable par le frontend, les dates <strong>planifiées
 * </strong> (module {@code wbs}), les dates <strong>réelles</strong> et l'avancement issus du
 * module {@code execution}, ainsi que l'écart de fin en jours.
 */
public record ScheduleViewRow(
    UUID workItemId,
    String name,
    WorkItemType type,
    WorkItemStatus status,
    UUID parentId,
    Instant plannedStart,
    Instant plannedEnd,
    Instant actualStart,
    Instant actualEnd,
    BigDecimal progress,
    Long endVarianceDays) {}
