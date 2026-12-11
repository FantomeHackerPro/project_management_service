package fr.ece.project_management_service.enums;

/**
 * Portée d'une demande d'autorisation adressée à Security Service (PRD §6.2 / §9).
 *
 * <p>La portée est toujours construite à partir des données détenues par le service métier
 * (organisation ou projet), jamais depuis le frontend (SEC-INT-F-005).
 */
public enum ScopeType {
  PLATFORM,
  ORGANIZATION,
  PROJECT;

  /**
   * La portée exige-t-elle un {@code scopeId} ? Il est obligatoire pour {@link #ORGANIZATION} et
   * {@link #PROJECT}, et interdit pour {@link #PLATFORM} (PRD §6.2).
   */
  public boolean requiresScopeId() {
    return this != PLATFORM;
  }
}
