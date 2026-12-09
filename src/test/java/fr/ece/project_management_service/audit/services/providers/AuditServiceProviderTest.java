package fr.ece.project_management_service.audit.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.dtos.response.AuditRecordResponse;
import fr.ece.project_management_service.audit.entities.AuditRecord;
import fr.ece.project_management_service.audit.mapper.AuditRecordMapper;
import fr.ece.project_management_service.audit.repository.AuditRecordRepository;
import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditScopeVerifier;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.enums.AuditAction;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/** Règles de la piste d'audit (CON-005, PMS §11, SEC-014). */
@ExtendWith(MockitoExtension.class)
class AuditServiceProviderTest {

  @Mock private AuditRecordRepository auditRecordRepository;
  @Mock private AuditScopeVerifier scopeVerifier;
  @Mock private AuditRecordMapper mapper;
  @Mock private CurrentActor currentActor;

  private AuditServiceProvider provider;
  private UUID projectId;
  private UUID organizationId;

  @BeforeEach
  void setUp() {
    provider = new AuditServiceProvider(auditRecordRepository, scopeVerifier, mapper, currentActor);
    projectId = UUID.randomUUID();
    organizationId = UUID.randomUUID();
  }

  @Test
  void publishPersistsAuditRecordWithScopeAndAction() {
    when(auditRecordRepository.save(any(AuditRecord.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.publish(
        new AuditEvent(
            "alice",
            AuditAction.CREATE,
            "PROJECT",
            projectId.toString(),
            organizationId,
            projectId,
            Map.of("name", "Alpha")));

    ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
    verify(auditRecordRepository).save(captor.capture());
    AuditRecord record = captor.getValue();
    assertThat(record.getActorUserId()).isEqualTo("alice");
    assertThat(record.getAction()).isEqualTo(AuditAction.CREATE);
    assertThat(record.getResourceType()).isEqualTo("PROJECT");
    assertThat(record.getResourceId()).isEqualTo(projectId.toString());
    assertThat(record.getOrganizationId()).isEqualTo(organizationId);
    assertThat(record.getProjectId()).isEqualTo(projectId);
    assertThat(record.getChangeSummary()).containsEntry("name", "Alpha");
    assertThat(record.getOccurredAt()).isNotNull();
  }

  @Test
  void publishRejectsSummaryContainingSecretKey() {
    assertThatThrownBy(
            () ->
                provider.publish(
                    new AuditEvent(
                        "alice",
                        AuditAction.UPDATE,
                        "PROJECT",
                        projectId.toString(),
                        organizationId,
                        projectId,
                        Map.of("password", "s3cr3t"))))
        .isInstanceOf(IllegalArgumentException.class);
    verify(auditRecordRepository, never()).save(any());
  }

  @Test
  void publishRejectsSecretKeyInsideNestedMap() {
    assertThatThrownBy(
            () ->
                provider.publish(
                    new AuditEvent(
                        "alice",
                        AuditAction.UPDATE,
                        "PROJECT",
                        projectId.toString(),
                        organizationId,
                        projectId,
                        Map.of("credentials", Map.of("api_key", "xxx")))))
        .isInstanceOf(IllegalArgumentException.class);
    verify(auditRecordRepository, never()).save(any());
  }

  @Test
  void publishAcceptsNullSummary() {
    when(auditRecordRepository.save(any(AuditRecord.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    provider.publish(
        new AuditEvent(
            "alice", AuditAction.DELETE, "PROJECT", projectId.toString(), null, null, null));

    verify(auditRecordRepository).save(any(AuditRecord.class));
  }

  @Test
  void listForProjectVerifiesScopeThenMapsPage() {
    when(currentActor.userId()).thenReturn("alice");
    AuditRecord record = new AuditRecord();
    record.setId(UUID.randomUUID());
    record.setActorUserId("alice");
    record.setAction(AuditAction.CREATE);
    record.setResourceType("PROJECT");
    record.setProjectId(projectId);
    record.setOccurredAt(Instant.now());
    when(auditRecordRepository.findByProjectId(any(UUID.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(record)));
    AuditRecordResponse expected =
        new AuditRecordResponse(
            record.getId(),
            "alice",
            AuditAction.CREATE,
            "PROJECT",
            projectId.toString(),
            organizationId,
            projectId,
            null,
            null,
            record.getOccurredAt());
    when(mapper.toResponse(record)).thenReturn(expected);

    PageResponse<AuditRecordResponse> page = provider.listForProject(projectId, 0, 20, null);

    verify(scopeVerifier).verifyReadable(projectId, "alice");
    assertThat(page.content()).containsExactly(expected);
  }
}
