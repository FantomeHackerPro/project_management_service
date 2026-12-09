package fr.ece.project_management_service.audit.services.providers;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import fr.ece.project_management_service.audit.mapper.AuditRecordMapper;
import fr.ece.project_management_service.audit.repository.AuditRecordRepository;
import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditScopeVerifier;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.enums.AuditAction;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * SEC-014 — aucune donnée sensible (secret, jeton, identifiant) n'est persistée dans le résumé de
 * la piste d'audit ({@code change_summary}). La journalisation échoue en <em>fail closed</em> dès
 * qu'une clé évoque un secret, y compris dans les maps imbriquées.
 */
@ExtendWith(MockitoExtension.class)
class NoSecretLeakTest {

  @Mock private AuditRecordRepository auditRecordRepository;
  @Mock private AuditScopeVerifier scopeVerifier;
  @Mock private AuditRecordMapper mapper;
  @Mock private CurrentActor currentActor;

  private AuditServiceProvider provider;
  private UUID projectId;

  @BeforeEach
  void setUp() {
    provider = new AuditServiceProvider(auditRecordRepository, scopeVerifier, mapper, currentActor);
    projectId = UUID.randomUUID();
  }

  private AuditEvent event(Map<String, Object> summary) {
    return new AuditEvent(
        "alice", AuditAction.CREATE, "PROJECT", projectId.toString(), null, projectId, summary);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "password",
        "passwd",
        "secret",
        "token",
        "credential",
        "authorization",
        "api_key",
        "apikey",
        "private_key",
        "privatekey"
      })
  void forbiddenKeyFragmentsAreRejected(String fragment) {
    assertThatThrownBy(() -> provider.publish(event(Map.of(fragment, "value"))))
        .isInstanceOf(IllegalArgumentException.class);
    verify(auditRecordRepository, never()).save(any());
  }

  @Test
  void secretKeyInNestedMapIsRejected() {
    assertThatThrownBy(() -> provider.publish(event(Map.of("meta", Map.of("access_token", "abc")))))
        .isInstanceOf(IllegalArgumentException.class);
    verify(auditRecordRepository, never()).save(any());
  }

  @Test
  void keyFragmentMatchingIsCaseInsensitive() {
    assertThatThrownBy(() -> provider.publish(event(Map.of("ClientSecret", "abc"))))
        .isInstanceOf(IllegalArgumentException.class);
    verify(auditRecordRepository, never()).save(any());
  }
}
