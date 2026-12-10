package fr.ece.project_management_service.finance.services.providers;

import fr.ece.project_management_service.finance.dtos.response.BudgetVarianceResponse;
import fr.ece.project_management_service.finance.entities.Budget;
import fr.ece.project_management_service.finance.entities.CostRecord;
import fr.ece.project_management_service.finance.money.MoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.BudgetRepository;
import fr.ece.project_management_service.finance.repository.CostRecordRepository;
import fr.ece.project_management_service.finance.services.BudgetVarianceService;
import fr.ece.project_management_service.finance.services.FinanceAuthorization;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calcul de l'écart budget prévu / consommation réelle — implémentation <strong>provisoire et
 * remplaçable</strong> (OQ-008).
 *
 * <p>Règle retenue par défaut : agrégation par <strong>devise</strong> ; {@code variance =
 * budgetTotal − actualCostTotal} (coûts <strong>réalisés</strong> uniquement). Les coûts planifiés
 * sont exposés séparément. Le calcul est <strong>non destructif</strong> (lecture seule) et les
 * subtilités monétaires sont isolées derrière {@link MoneyRoundingPolicy}.
 */
@Service
@Transactional(readOnly = true)
public class BudgetVarianceServiceProvider implements BudgetVarianceService {

  private static final String RESOURCE_TYPE = "FINANCE_VARIANCE";
  private static final String ACTION = "finance.variance.read";

  private final BudgetRepository budgetRepository;
  private final CostRecordRepository costRecordRepository;
  private final FinanceAuthorization authorization;
  private final MoneyRoundingPolicy moneyRoundingPolicy;

  public BudgetVarianceServiceProvider(
      BudgetRepository budgetRepository,
      CostRecordRepository costRecordRepository,
      FinanceAuthorization authorization,
      MoneyRoundingPolicy moneyRoundingPolicy) {
    this.budgetRepository = budgetRepository;
    this.costRecordRepository = costRecordRepository;
    this.authorization = authorization;
    this.moneyRoundingPolicy = moneyRoundingPolicy;
  }

  @Override
  public List<BudgetVarianceResponse> computeVariance(UUID projectId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Map<String, Totals> byCurrency = new TreeMap<>();
    for (Budget budget : budgetRepository.findByProjectIdAndDeletedAtIsNull(projectId)) {
      totals(byCurrency, budget.getCurrency()).budget =
          totals(byCurrency, budget.getCurrency()).budget.add(budget.getAmount());
    }
    for (CostRecord cost : costRecordRepository.findByProjectIdAndDeletedAtIsNull(projectId)) {
      Totals totals = totals(byCurrency, cost.getCurrency());
      if (cost.isPlanned()) {
        totals.plannedCost = totals.plannedCost.add(cost.getAmount());
      } else {
        totals.actualCost = totals.actualCost.add(cost.getAmount());
      }
    }
    List<BudgetVarianceResponse> result = new ArrayList<>();
    for (Map.Entry<String, Totals> entry : byCurrency.entrySet()) {
      Totals totals = entry.getValue();
      result.add(
          new BudgetVarianceResponse(
              entry.getKey(),
              moneyRoundingPolicy.round(totals.budget),
              moneyRoundingPolicy.round(totals.plannedCost),
              moneyRoundingPolicy.round(totals.actualCost),
              moneyRoundingPolicy.round(totals.budget.subtract(totals.actualCost))));
    }
    return result;
  }

  private Totals totals(Map<String, Totals> byCurrency, String currency) {
    return byCurrency.computeIfAbsent(currency, key -> new Totals());
  }

  /** Accumulateurs par devise (mutables) pour l'agrégation prévu/réalisé. */
  private static final class Totals {
    private BigDecimal budget = BigDecimal.ZERO;
    private BigDecimal plannedCost = BigDecimal.ZERO;
    private BigDecimal actualCost = BigDecimal.ZERO;
  }
}
