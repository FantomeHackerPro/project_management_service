package fr.ece.project_management_service.finance.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.enums.BudgetType;
import fr.ece.project_management_service.finance.dtos.request.BudgetCreateRequest;
import fr.ece.project_management_service.finance.dtos.request.BudgetUpdateRequest;
import fr.ece.project_management_service.finance.dtos.response.BudgetResponse;
import fr.ece.project_management_service.finance.entities.Budget;
import fr.ece.project_management_service.finance.mapper.BudgetMapper;
import fr.ece.project_management_service.finance.money.MoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.BudgetRepository;
import fr.ece.project_management_service.finance.services.BudgetService;
import fr.ece.project_management_service.finance.services.FinanceAuthorization;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link BudgetService} (PMS-FIN-001/005). */
@Service
@Transactional
public class BudgetServiceProvider implements BudgetService {

  private static final Set<String> SORTABLE =
      Set.of("type", "currency", "amount", "createdAt", "updatedAt");
  private static final String RESOURCE_TYPE = "FINANCE_BUDGET";
  private static final String ACTION = "finance.budget.manage";

  private final BudgetRepository budgetRepository;
  private final FinanceAuthorization authorization;
  private final BudgetMapper mapper;
  private final MoneyRoundingPolicy moneyRoundingPolicy;
  private final AuditEventPublisher auditPublisher;

  public BudgetServiceProvider(
      BudgetRepository budgetRepository,
      FinanceAuthorization authorization,
      BudgetMapper mapper,
      MoneyRoundingPolicy moneyRoundingPolicy,
      AuditEventPublisher auditPublisher) {
    this.budgetRepository = budgetRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.moneyRoundingPolicy = moneyRoundingPolicy;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public BudgetResponse create(UUID projectId, BudgetCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Budget budget = new Budget();
    budget.setProjectId(projectId);
    apply(
        budget,
        request.type(),
        request.currency(),
        request.amount(),
        request.periodStart(),
        request.periodEnd());
    budget.setCreatedBy(actor);
    budget.setUpdatedBy(actor);
    Budget saved = budgetRepository.save(budget);
    publish(actor, AuditAction.CREATE, saved);
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public BudgetResponse get(UUID projectId, UUID budgetId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, budgetId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireBudget(projectId, budgetId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<BudgetResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<Budget> result = budgetRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  @Override
  public BudgetResponse update(UUID projectId, UUID budgetId, BudgetUpdateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, budgetId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Budget budget = authorization.requireBudget(projectId, budgetId);
    apply(
        budget,
        request.type(),
        request.currency(),
        request.amount(),
        request.periodStart(),
        request.periodEnd());
    budget.setUpdatedBy(actor);
    Budget saved = budgetRepository.save(budget);
    publish(actor, AuditAction.UPDATE, saved);
    return mapper.toResponse(saved);
  }

  @Override
  public void delete(UUID projectId, UUID budgetId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, budgetId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    Budget budget = authorization.requireBudget(projectId, budgetId);
    budget.setDeletedAt(Instant.now());
    budget.setUpdatedBy(actor);
    Budget saved = budgetRepository.save(budget);
    publish(actor, AuditAction.DELETE, saved);
  }

  private void apply(
      Budget budget,
      BudgetType type,
      String currency,
      BigDecimal amount,
      LocalDate periodStart,
      LocalDate periodEnd) {
    if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
      throw new BusinessRuleViolationException(
          "La fin de période ne peut précéder le début de période.");
    }
    budget.setType(type);
    budget.setCurrency(currency.toUpperCase(Locale.ROOT));
    budget.setAmount(moneyRoundingPolicy.round(amount));
    budget.setPeriodStart(periodStart);
    budget.setPeriodEnd(periodEnd);
  }

  private void publish(String actor, AuditAction action, Budget budget) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            action,
            "BUDGET",
            budget.getId() == null ? null : budget.getId().toString(),
            null,
            budget.getProjectId(),
            Map.of("type", budget.getType().name(), "currency", budget.getCurrency())));
  }
}
