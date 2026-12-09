package fr.ece.project_management_service.finance.dtos.response;

import java.math.BigDecimal;

/**
 * Écart prévu/réalisé agrégé par devise (PMS-FIN-004).
 *
 * <p>Règle retenue par défaut (OQ-008) : {@code variance = budgetTotal − actualCostTotal}, soit
 * l'écart entre le total des enveloppes budgétaires et la consommation <strong>réelle</strong>
 * (coûts non planifiés). Un écart négatif signale un dépassement. Les règles exactes de devise,
 * précision et arrondi restent à valider (OQ-008) et sont isolées derrière {@code
 * MoneyRoundingPolicy}.
 *
 * @param currency code devise ISO 4217 regroupant les montants
 * @param budgetTotal somme des enveloppes budgétaires de la devise
 * @param plannedCostTotal somme des coûts planifiés de la devise
 * @param actualCostTotal somme des coûts réalisés de la devise
 * @param variance écart prévu − réalisé ({@code budgetTotal − actualCostTotal})
 */
public record BudgetVarianceResponse(
    String currency,
    BigDecimal budgetTotal,
    BigDecimal plannedCostTotal,
    BigDecimal actualCostTotal,
    BigDecimal variance) {}
