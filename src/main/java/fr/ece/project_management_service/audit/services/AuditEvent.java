package fr.ece.project_management_service.audit.services;

import fr.ece.project_management_service.enums.AuditAction;
import java.util.Map;
import java.util.UUID;

/**
 * Événement d'audit publié par les autres modules (CON-005, PMS §11).
 *
 * <p>Il décrit <strong>quoi</strong> a été fait (action, ressource, portée) et <strong>par
 * qui</strong> ; l'horodatage et l'identifiant de corrélation sont complétés par la piste d'audit
 * au moment de la persistance. Le résumé des changements ne doit contenir <strong>aucun
 * secret</strong> (SEC-014).
 *
 * @param actorUserId identifiant externe ASPEN de l'acteur (obligatoire)
 * @param action action journalisée (obligatoire)
 * @param resourceType type de ressource concernée, ex. {@code PROJECT} (obligatoire)
 * @param resourceId identifiant de la ressource concernée (facultatif)
 * @param organizationId portée organisation (facultative)
 * @param projectId portée projet (facultative)
 * @param changeSummary résumé des changements, sans secret (facultatif)
 */
public record AuditEvent(
    String actorUserId,
    AuditAction action,
    String resourceType,
    String resourceId,
    UUID organizationId,
    UUID projectId,
    Map<String, Object> changeSummary) {

  public AuditEvent {
    if (actorUserId == null || actorUserId.isBlank()) {
      throw new IllegalArgumentException("L'acteur est obligatoire pour un événement d'audit.");
    }
    if (action == null) {
      throw new IllegalArgumentException("L'action est obligatoire pour un événement d'audit.");
    }
    if (resourceType == null || resourceType.isBlank()) {
      throw new IllegalArgumentException(
          "Le type de ressource est obligatoire pour un événement d'audit.");
    }
  }
}
