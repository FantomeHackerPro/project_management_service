package fr.ece.project_management_service.finance.services.providers;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import fr.ece.project_management_service.enums.AuditAction;
import fr.ece.project_management_service.finance.dtos.request.CostRecordCreateRequest;
import fr.ece.project_management_service.finance.dtos.response.CostRecordResponse;
import fr.ece.project_management_service.finance.entities.CostRecord;
import fr.ece.project_management_service.finance.mapper.CostRecordMapper;
import fr.ece.project_management_service.finance.money.MoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.CostRecordRepository;
import fr.ece.project_management_service.finance.services.CostService;
import fr.ece.project_management_service.finance.services.FinanceAuthorization;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation du contrat {@link CostService} (PMS-FIN-002/003). */
@Service
@Transactional
public class CostServiceProvider implements CostService {

  private static final Set<String> SORTABLE =
      Set.of("category", "recordDate", "currency", "amount", "createdAt");
  private static final String RESOURCE_TYPE = "FINANCE_COST";
  private static final String ACTION = "finance.cost.manage";

  private final CostRecordRepository costRecordRepository;
  private final FinanceAuthorization authorization;
  private final CostRecordMapper mapper;
  private final MoneyRoundingPolicy moneyRoundingPolicy;
  private final AuditEventPublisher auditPublisher;

  public CostServiceProvider(
      CostRecordRepository costRecordRepository,
      FinanceAuthorization authorization,
      CostRecordMapper mapper,
      MoneyRoundingPolicy moneyRoundingPolicy,
      AuditEventPublisher auditPublisher) {
    this.costRecordRepository = costRecordRepository;
    this.authorization = authorization;
    this.mapper = mapper;
    this.moneyRoundingPolicy = moneyRoundingPolicy;
    this.auditPublisher = auditPublisher;
  }

  @Override
  public CostRecordResponse create(UUID projectId, CostRecordCreateRequest request) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    String actor = authorization.actorId();
    authorization.requireWorkItem(projectId, request.workItemId());
    authorization.requireResource(projectId, request.resourceId());
    CostRecord cost = new CostRecord();
    cost.setProjectId(projectId);
    cost.setWorkItemId(request.workItemId());
    cost.setResourceId(request.resourceId());
    cost.setCategory(request.category());
    cost.setAmount(moneyRoundingPolicy.round(request.amount()));
    cost.setPlanned(request.planned());
    cost.setRecordDate(request.recordDate());
    cost.setCurrency(request.currency().toUpperCase(Locale.ROOT));
    cost.setSource(request.source());
    cost.setCreatedBy(actor);
    cost.setUpdatedBy(actor);
    CostRecord saved = costRecordRepository.save(cost);
    publish(actor, saved);
    return mapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public CostRecordResponse get(UUID projectId, UUID costId) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, costId.toString(), projectId);
    authorization.requireProjectAccess(projectId);
    return mapper.toResponse(authorization.requireCostRecord(projectId, costId));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<CostRecordResponse> list(
      UUID projectId, Integer page, Integer size, String sort) {
    authorization.requireAuthorized(ACTION, RESOURCE_TYPE, null, projectId);
    authorization.requireProjectAccess(projectId);
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    Page<CostRecord> result =
        costRecordRepository.findByProjectIdAndDeletedAtIsNull(projectId, pageable);
    return PageResponse.from(result, mapper::toResponse);
  }

  private void publish(String actor, CostRecord cost) {
    auditPublisher.publish(
        new AuditEvent(
            actor,
            AuditAction.CREATE,
            "COST_RECORD",
            cost.getId() == null ? null : cost.getId().toString(),
            null,
            cost.getProjectId(),
            Map.of(
                "category", cost.getCategory().name(),
                "planned", Boolean.toString(cost.isPlanned()))));
  }
}
