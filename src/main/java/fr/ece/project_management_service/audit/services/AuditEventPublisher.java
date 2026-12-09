package fr.ece.project_management_service.audit.services;

/**
 * Contrat de publication d'événements d'audit (CON-005).
 *
 * <p>Les modules métier ({@code organisation}, {@code projet}, …) publient les opérations sensibles
 * via cette interface, sans jamais accéder au repository du module {@code audit} (ARC-012).
 */
public interface AuditEventPublisher {

  /** Journalise une opération sensible. */
  void publish(AuditEvent event);
}
