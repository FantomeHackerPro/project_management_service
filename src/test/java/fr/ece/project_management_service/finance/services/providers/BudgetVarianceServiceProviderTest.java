package fr.ece.project_management_service.finance.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.enums.BudgetType;
import fr.ece.project_management_service.enums.CostCategory;
import fr.ece.project_management_service.finance.dtos.response.BudgetVarianceResponse;
import fr.ece.project_management_service.finance.entities.Budget;
import fr.ece.project_management_service.finance.entities.CostRecord;
import fr.ece.project_management_service.finance.money.HalfUpMoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.BudgetRepository;
import fr.ece.project_management_service.finance.repository.CostRecordRepository;
import fr.ece.project_management_service.finance.services.FinanceAuthorization;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Calcul de l'écart prévu/réalisé par devise (PMS-FIN-004, OQ-008). */
@ExtendWith(MockitoExtension.class)
class BudgetVarianceServiceProviderTest {

  @Mock private BudgetRepository budgetRepository;
  @Mock private CostRecordRepository costRecordRepository;
  @Mock private FinanceAuthorization authorization;

  private BudgetVarianceServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new BudgetVarianceServiceProvider(
            budgetRepository, costRecordRepository, authorization, new HalfUpMoneyRoundingPolicy());
    projectId = UUID.randomUUID();
  }

  @Test
  void computesVarianceByCurrency() {
    when(budgetRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(List.of(budget("EUR", "1000.00"), budget("EUR", "500.00")));
    when(costRecordRepository.findByProjectIdAndDeletedAtIsNull(projectId))
        .thenReturn(
            List.of(
                cost("EUR", "200.00", true),
                cost("EUR", "700.00", false),
                cost("USD", "50.00", false)));

    List<BudgetVarianceResponse> result = provider.computeVariance(projectId);

    assertThat(result).hasSize(2);

    BudgetVarianceResponse eur = result.get(0);
    assertThat(eur.currency()).isEqualTo("EUR");
    assertThat(eur.budgetTotal()).isEqualByComparingTo("1500.00");
    assertThat(eur.plannedCostTotal()).isEqualByComparingTo("200.00");
    assertThat(eur.actualCostTotal()).isEqualByComparingTo("700.00");
    assertThat(eur.variance()).isEqualByComparingTo("800.00");

    BudgetVarianceResponse usd = result.get(1);
    assertThat(usd.currency()).isEqualTo("USD");
    assertThat(usd.budgetTotal()).isEqualByComparingTo("0.00");
    assertThat(usd.actualCostTotal()).isEqualByComparingTo("50.00");
    assertThat(usd.variance()).isEqualByComparingTo("-50.00");
  }

  @Test
  void validatesProjectAccess() {
    doThrow(new org.springframework.security.access.AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(projectId);

    assertThatThrownBy(() -> provider.computeVariance(projectId))
        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
  }

  private Budget budget(String currency, String amount) {
    Budget budget = new Budget();
    budget.setProjectId(projectId);
    budget.setType(BudgetType.INITIAL);
    budget.setCurrency(currency);
    budget.setAmount(new BigDecimal(amount));
    return budget;
  }

  private CostRecord cost(String currency, String amount, boolean planned) {
    CostRecord cost = new CostRecord();
    cost.setProjectId(projectId);
    cost.setCategory(CostCategory.OTHER);
    cost.setCurrency(currency);
    cost.setAmount(new BigDecimal(amount));
    cost.setPlanned(planned);
    cost.setRecordDate(LocalDate.parse("2026-06-01"));
    return cost;
  }
}
