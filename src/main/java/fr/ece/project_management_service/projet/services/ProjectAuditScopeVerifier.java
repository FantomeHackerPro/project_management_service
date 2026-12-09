package fr.ece.project_management_service.projet.services;

import fr.ece.project_management_service.audit.services.AuditScopeVerifier;
import fr.ece.project_management_service.projet.entities.Project;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implémentation, côté module {@code projet}, du port {@link AuditScopeVerifier} du module {@code
 * audit} (inversion de dépendance : {@code projet} dépend déjà de {@code audit} pour publier ses
 * événements, ARC-016).
 *
 * <p>Réutilise la garde d'autorisation projet : le projet doit exister (404) et être visible par
 * l'acteur (créateur ou membre actif), sinon 403 — protection anti-IDOR (SEC-016/017).
 */
@Component
public class ProjectAuditScopeVerifier implements AuditScopeVerifier {

  private final ProjectAuthorization authorization;

  public ProjectAuditScopeVerifier(ProjectAuthorization authorization) {
    this.authorization = authorization;
  }

  @Override
  public void verifyReadable(UUID projectId, String actorUserId) {
    Project project = authorization.requireProject(projectId);
    authorization.requireViewable(project, actorUserId);
  }
}
