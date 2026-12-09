package fr.ece.project_management_service.ressource.services.providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.common.exception.BusinessRuleViolationException;
import fr.ece.project_management_service.ressource.dtos.request.OverloadExceptionCreateRequest;
import fr.ece.project_management_service.ressource.dtos.response.OverloadExceptionResponse;
import fr.ece.project_management_service.ressource.entities.OverloadException;
import fr.ece.project_management_service.ressource.mapper.OverloadExceptionMapper;
import fr.ece.project_management_service.ressource.repository.OverloadExceptionRepository;
import fr.ece.project_management_service.ressource.services.ResourceAuthorization;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Règles métier des exceptions de surcharge (PMS-RES-006). */
@ExtendWith(MockitoExtension.class)
class OverloadExceptionServiceProviderTest {

  @Mock private OverloadExceptionRepository overloadExceptionRepository;
  @Mock private ResourceAuthorization authorization;
  @Mock private OverloadExceptionMapper mapper;
  @Mock private AuditEventPublisher auditPublisher;

  private OverloadExceptionServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider =
        new OverloadExceptionServiceProvider(
            overloadExceptionRepository, authorization, mapper, auditPublisher);
    projectId = UUID.randomUUID();
  }

  @Test
  void createRequiresOverloadPermission() {
    doThrow(new AccessDeniedException("refusé"))
        .when(authorization)
        .requireOverloadPermission(projectId);
    UUID resourceId = UUID.randomUUID();

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId,
                    new OverloadExceptionCreateRequest(
                        resourceId, Instant.now(), Instant.now().plusSeconds(3600), "pic")))
        .isInstanceOf(AccessDeniedException.class);
    verify(overloadExceptionRepository, never()).save(any());
  }

  @Test
  void createConfirmsAndAudits() {
    when(authorization.actorId()).thenReturn("alice");
    UUID resourceId = UUID.randomUUID();
    Instant start = Instant.parse("2026-05-01T00:00:00Z");
    Instant end = Instant.parse("2026-05-02T00:00:00Z");
    when(overloadExceptionRepository.save(any(OverloadException.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(mapper.toResponse(any(OverloadException.class)))
        .thenReturn(
            new OverloadExceptionResponse(
                UUID.randomUUID(), projectId, resourceId, start, end, "alice", "pic", null, null));

    provider.create(projectId, new OverloadExceptionCreateRequest(resourceId, start, end, "pic"));

    ArgumentCaptor<OverloadException> captor = ArgumentCaptor.forClass(OverloadException.class);
    verify(overloadExceptionRepository).save(captor.capture());
    assertThat(captor.getValue().getConfirmedByUserId()).isEqualTo("alice");
    assertThat(captor.getValue().getResourceId()).isEqualTo(resourceId);
    verify(auditPublisher).publish(any(AuditEvent.class));
  }

  @Test
  void createRejectsPeriodEndBeforeStart() {
    when(authorization.actorId()).thenReturn("alice");
    UUID resourceId = UUID.randomUUID();
    Instant start = Instant.parse("2026-05-02T00:00:00Z");
    Instant end = Instant.parse("2026-05-01T00:00:00Z");

    assertThatThrownBy(
            () ->
                provider.create(
                    projectId, new OverloadExceptionCreateRequest(resourceId, start, end, "pic")))
        .isInstanceOf(BusinessRuleViolationException.class);
    verify(overloadExceptionRepository, never()).save(any());
  }
}
