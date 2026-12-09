package fr.ece.project_management_service.finance.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.enums.BudgetType;
import fr.ece.project_management_service.finance.dtos.request.BudgetCreateRequest;
import fr.ece.project_management_service.finance.dtos.request.BudgetUpdateRequest;
import fr.ece.project_management_service.finance.dtos.response.BudgetResponse;
import fr.ece.project_management_service.finance.entities.Budget;
import fr.ece.project_management_service.finance.mapper.BudgetMapper;
import fr.ece.project_management_service.finance.money.MoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.BudgetRepository;
import fr.ece.project_management_service.finance.services.FinanceAuthorization;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Règles métier du provider de budgets (PMS-FIN-001/005). */
@ExtendWith(MockitoExtension.class)
class BudgetServiceProviderTest {

  @Mock private BudgetRepository budgetRepository;
  @Mock private FinanceAuthorization authorization;
  @Mock private BudgetMapper mapper;
  @Mock private MoneyRoundingPolicy moneyRoundingPolicy;
  @Mock private AuditEventPublisher auditPublisher;

  private BudgetServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new BudgetServiceProvider(
            budgetRepository, authorization, mapper, moneyRoundingPolicy, auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createNormalizesAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(moneyRoundingPolicy.round(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(budgetRepository.save(any(Budget.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Budget.class)))
        .thenReturn(
            new BudgetResponse(
                UUID.randomUUID(),
                projectId,
                BudgetType.INITIAL,
                "EUR",
                new BigDecimal("1000.00"),
                null,
                null,
                null,
                null));

    provider.create(
        projectId,
        new BudgetCreateRequest(BudgetType.INITIAL, "eur", new BigDecimal("1000.00"), null, null));

    ArgumentCaptor<Budget> captor = ArgumentCaptor.forClass(Budget.class);
    verify(budgetRepository).save(captor.capture());
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    assertThat(captor.getValue().getType()).isEqualTo(BudgetType.INITIAL);
    assertThat(captor.getValue().getCurrency()).isEqualTo("EUR");
    assertThat(captor.getValue().getAmount()).isEqualByComparingTo("1000.00");
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsPeriodEndBeforeStart() {
    when(authorization.actorId()).thenReturn("alice");

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new BudgetCreateRequest(
                        BudgetType.INITIAL,
                        "EUR",
                        new BigDecimal("100"),
                        LocalDate.parse("2026-06-10"),
                        LocalDate.parse("2026-06-01"))))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(budgetRepository, never()).save(any());
  }

  @Test
  void updateAppliesAmount() {
    UUID id = UUID.randomUUID();
    Budget target = new Budget();
    target.setProjectId(projectId);
    target.setType(BudgetType.INITIAL);
    target.setCurrency("EUR");
    target.setAmount(new BigDecimal("100.00"));
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireBudget(projectId, id)).thenReturn(target);
    when(moneyRoundingPolicy.round(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(budgetRepository.save(any(Budget.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(Budget.class)))
        .thenReturn(
            new BudgetResponse(
                id,
                projectId,
                BudgetType.REVISED,
                "EUR",
                new BigDecimal("250.00"),
                null,
                null,
                null,
                null));

    provider.update(
        projectId,
        id,
        new BudgetUpdateRequest(BudgetType.REVISED, "EUR", new BigDecimal("250.00"), null, null));

    assertThat(target.getAmount()).isEqualByComparingTo("250.00");
    assertThat(target.getType()).isEqualTo(BudgetType.REVISED);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void deleteSoftDeletesBudget() {
    UUID id = UUID.randomUUID();
    Budget target = new Budget();
    target.setProjectId(projectId);
    target.setType(BudgetType.INITIAL);
    target.setCurrency("EUR");
    when(authorization.actorId()).thenReturn("alice");
    when(authorization.requireBudget(projectId, id)).thenReturn(target);
    when(budgetRepository.save(any(Budget.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.delete(projectId, id);

    assertThat(target.getDeletedAt()).isNotNull();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createValidatesProjectAccess() {
    doThrow(new org.springframework.security.access.AccessDeniedException("refusé"))
        .when(authorization)
        .requireProjectAccess(eq(projectId));

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new BudgetCreateRequest(
                        BudgetType.INITIAL, "EUR", new BigDecimal("10.00"), null, null)))
        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    verify(budgetRepository, never()).save(any());
  }
}
