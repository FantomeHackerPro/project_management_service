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
import fr.ece.project_management_service.common.exception.ResourceNotFoundException;
import fr.ece.project_management_service.enums.CostCategory;
import fr.ece.project_management_service.finance.dtos.request.CostRecordCreateRequest;
import fr.ece.project_management_service.finance.dtos.response.CostRecordResponse;
import fr.ece.project_management_service.finance.entities.CostRecord;
import fr.ece.project_management_service.finance.mapper.CostRecordMapper;
import fr.ece.project_management_service.finance.money.MoneyRoundingPolicy;
import fr.ece.project_management_service.finance.repository.CostRecordRepository;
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

/** Règles métier du provider de coûts (PMS-FIN-002/003). */
@ExtendWith(MockitoExtension.class)
class CostServiceProviderTest {

  @Mock private CostRecordRepository costRecordRepository;
  @Mock private FinanceAuthorization authorization;
  @Mock private CostRecordMapper mapper;
  @Mock private MoneyRoundingPolicy moneyRoundingPolicy;
  @Mock private AuditEventPublisher auditPublisher;

  private CostServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new CostServiceProvider(
            costRecordRepository, authorization, mapper, moneyRoundingPolicy, auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createPersistsAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    when(moneyRoundingPolicy.round(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(costRecordRepository.save(any(CostRecord.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(CostRecord.class)))
        .thenReturn(
            new CostRecordResponse(
                UUID.randomUUID(),
                projectId,
                null,
                null,
                CostCategory.LABOR,
                new BigDecimal("400.00"),
                false,
                LocalDate.parse("2026-06-01"),
                "EUR",
                null,
                null,
                null));

    provider.create(
        projectId,
        new CostRecordCreateRequest(
            null,
            null,
            CostCategory.LABOR,
            new BigDecimal("400.00"),
            false,
            LocalDate.parse("2026-06-01"),
            "eur",
            null));

    ArgumentCaptor<CostRecord> captor = ArgumentCaptor.forClass(CostRecord.class);
    verify(costRecordRepository).save(captor.capture());
    assertThat(captor.getValue().getProjectId()).isEqualTo(projectId);
    assertThat(captor.getValue().getCategory()).isEqualTo(CostCategory.LABOR);
    assertThat(captor.getValue().getCurrency()).isEqualTo("EUR");
    assertThat(captor.getValue().isPlanned()).isFalse();
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsUnknownWorkItem() {
    when(authorization.actorId()).thenReturn("alice");
    UUID workItemId = UUID.randomUUID();
    doThrow(new ResourceNotFoundException("Activité introuvable."))
        .when(authorization)
        .requireWorkItem(projectId, workItemId);

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new CostRecordCreateRequest(
                        workItemId,
                        null,
                        CostCategory.MATERIAL,
                        new BigDecimal("10.00"),
                        true,
                        LocalDate.parse("2026-06-01"),
                        "EUR",
                        null)))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(costRecordRepository, never()).save(any());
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
                    new CostRecordCreateRequest(
                        null,
                        null,
                        CostCategory.OTHER,
                        new BigDecimal("10.00"),
                        true,
                        LocalDate.parse("2026-06-01"),
                        "EUR",
                        null)))
        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    verify(costRecordRepository, never()).save(any());
  }
}
