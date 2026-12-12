package fr.ece.project_management_service.execution.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.enums.ExecutionStatus;
import fr.ece.project_management_service.enums.WorkItemStatus;
import fr.ece.project_management_service.enums.WorkItemType;
import fr.ece.project_management_service.execution.dtos.response.VarianceResponse;
import fr.ece.project_management_service.execution.entities.ExecutionUpdate;
import fr.ece.project_management_service.execution.repository.ExecutionUpdateRepository;
import fr.ece.project_management_service.execution.services.ExecutionAuthorization;
import fr.ece.project_management_service.wbs.dtos.response.WorkItemResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Calcul des écarts entre dates planifiées et dates réelles. */
@ExtendWith(MockitoExtension.class)
class VarianceServiceProviderTest {

  @Mock private ExecutionAuthorization authorization;
  @Mock private ExecutionUpdateRepository repository;

  private VarianceServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider = new VarianceServiceProvider(authorization, repository);
    projectId = UUID.randomUUID();
  }

  private WorkItemResponse workItem(UUID id, Instant plannedStart, Instant plannedEnd) {
    return new WorkItemResponse(
        id,
        projectId,
        null,
        WorkItemType.TASK,
        "Tâche",
        null,
        new BigDecimal("8"),
        plannedStart,
        plannedEnd,
        WorkItemStatus.IN_PROGRESS,
        0,
        Instant.now(),
        Instant.now());
  }

  @Test
  void variancesComputeDayGapsAgainstLatestUpdate() {
    UUID itemId = UUID.randomUUID();
    WorkItemResponse item =
        workItem(
            itemId, Instant.parse("2026-06-01T00:00:00Z"), Instant.parse("2026-06-11T00:00:00Z"));
    ExecutionUpdate update = new ExecutionUpdate();
    update.setWorkItemId(itemId);
    update.setStatus(ExecutionStatus.IN_PROGRESS);
    update.setProgress(new BigDecimal("60.00"));
    update.setActualStart(Instant.parse("2026-06-03T00:00:00Z"));
    update.setActualEnd(Instant.parse("2026-06-15T00:00:00Z"));
    update.setCreatedAt(Instant.now());
    when(authorization.allWorkItems(projectId)).thenReturn(List.of(item));
    when(repository.findByWorkItemIdInAndDeletedAtIsNull(any())).thenReturn(List.of(update));

    List<VarianceResponse> result = provider.variances(projectId);

    assertThat(result).hasSize(1);
    VarianceResponse variance = result.get(0);
    assertThat(variance.startVarianceDays()).isEqualTo(2);
    assertThat(variance.endVarianceDays()).isEqualTo(4);
    assertThat(variance.durationVarianceDays()).isEqualTo(2);
    assertThat(variance.status()).isEqualTo(ExecutionStatus.IN_PROGRESS);
  }

  @Test
  void variancesWithoutUpdateHaveNullGaps() {
    UUID itemId = UUID.randomUUID();
    WorkItemResponse item =
        workItem(
            itemId, Instant.parse("2026-06-01T00:00:00Z"), Instant.parse("2026-06-11T00:00:00Z"));
    when(authorization.allWorkItems(projectId)).thenReturn(List.of(item));
    when(repository.findByWorkItemIdInAndDeletedAtIsNull(any())).thenReturn(List.of());

    List<VarianceResponse> result = provider.variances(projectId);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).startVarianceDays()).isNull();
    assertThat(result.get(0).endVarianceDays()).isNull();
    assertThat(result.get(0).durationVarianceDays()).isNull();
    assertThat(result.get(0).status()).isNull();
  }
}
