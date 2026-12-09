package fr.ece.project_management_service.audit.services.providers;

import fr.ece.project_management_service.audit.dtos.response.AuditRecordResponse;
import fr.ece.project_management_service.audit.entities.AuditRecord;
import fr.ece.project_management_service.audit.mapper.AuditRecordMapper;
import fr.ece.project_management_service.audit.repository.AuditRecordRepository;
import fr.ece.project_management_service.audit.services.AuditEvent;
import fr.ece.project_management_service.audit.services.AuditEventPublisher;
import fr.ece.project_management_service.audit.services.AuditScopeVerifier;
import fr.ece.project_management_service.audit.services.AuditService;
import fr.ece.project_management_service.configs.logging.CorrelationId;
import fr.ece.project_management_service.configs.security.CurrentActor;
import fr.ece.project_management_service.configs.web.PageResponse;
import fr.ece.project_management_service.configs.web.PagingSupport;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la piste d'audit (CON-005, PMS §11).
 *
 * <p>Assure à la fois la <strong>publication</strong> ({@link AuditEventPublisher}, consommée par
 * les autres modules) et la <strong>lecture</strong> ({@link AuditService}, exposée par l'API). La
 * journalisation s'exécute dans la transaction de l'opération métier déclenchante : une opération
 * sensible annulée n'est pas journalisée.
 */
@Service
@Transactional
public class AuditServiceProvider implements AuditService, AuditEventPublisher {

  private static final Set<String> SORTABLE = Set.of("occurredAt", "action", "actorUserId");

  /**
   * Fragments de clés interdits dans le résumé d'audit (SEC-014) : toute clé contenant l'un de ces
   * fragments fait échouer la journalisation (fail closed — un secret ne doit jamais être
   * persisté).
   */
  private static final List<String> FORBIDDEN_KEY_FRAGMENTS =
      List.of(
          "password",
          "passwd",
          "secret",
          "token",
          "credential",
          "authorization",
          "api_key",
          "apikey",
          "private_key",
          "privatekey");

  private final AuditRecordRepository auditRecordRepository;
  private final AuditScopeVerifier scopeVerifier;
  private final AuditRecordMapper mapper;
  private final CurrentActor currentActor;

  public AuditServiceProvider(
      AuditRecordRepository auditRecordRepository,
      AuditScopeVerifier scopeVerifier,
      AuditRecordMapper mapper,
      CurrentActor currentActor) {
    this.auditRecordRepository = auditRecordRepository;
    this.scopeVerifier = scopeVerifier;
    this.mapper = mapper;
    this.currentActor = currentActor;
  }

  @Override
  public void publish(AuditEvent event) {
    assertNoSecrets(event.changeSummary());

    AuditRecord record = new AuditRecord();
    record.setActorUserId(event.actorUserId());
    record.setAction(event.action());
    record.setResourceType(event.resourceType());
    record.setResourceId(event.resourceId());
    record.setOrganizationId(event.organizationId());
    record.setProjectId(event.projectId());
    record.setCorrelationId(CorrelationId.current());
    record.setChangeSummary(event.changeSummary());
    record.setOccurredAt(Instant.now());
    auditRecordRepository.save(record);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<AuditRecordResponse> listForProject(
      UUID projectId, Integer page, Integer size, String sort) {
    scopeVerifier.verifyReadable(projectId, currentActor.userId());
    Pageable pageable = PagingSupport.toPageable(page, size, sort, SORTABLE);
    return PageResponse.from(
        auditRecordRepository.findByProjectId(projectId, pageable), mapper::toResponse);
  }

  /**
   * Refuse toute clé de résumé évoquant un secret (SEC-014), y compris dans les maps imbriquées.
   */
  private void assertNoSecrets(Map<?, ?> summary) {
    if (summary == null) {
      return;
    }
    for (Map.Entry<?, ?> entry : summary.entrySet()) {
      String key = entry.getKey() == null ? "" : String.valueOf(entry.getKey());
      String normalized = key.toLowerCase(Locale.ROOT);
      if (FORBIDDEN_KEY_FRAGMENTS.stream().anyMatch(normalized::contains)) {
        throw new IllegalArgumentException(
            "SEC-014 : donnée sensible interdite dans le résumé d'audit (" + key + ").");
      }
      if (entry.getValue() instanceof Map<?, ?> nested) {
        assertNoSecrets(nested);
      }
    }
  }
}
