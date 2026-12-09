package fr.ece.project_management_service.integration.identity;

import java.util.Locale;

/**
 * Statut du compte ASPEN tel que fourni par Identity Service (KCB-009 / SEC-023).
 *
 * <p>Toute valeur absente, inconnue ou illisible devient {@link #UNKNOWN}, traité comme non actif :
 * les opérations protégées sont refusées (fail closed).
 */
public enum AspenAccountStatus {
  ACTIVE,
  INACTIVE,
  UNKNOWN;

  /**
   * Convertit une valeur textuelle en statut ; toute valeur non reconnue devient {@link #UNKNOWN}.
   */
  public static AspenAccountStatus parse(String value) {
    if (value == null) {
      return UNKNOWN;
    }
    try {
      return valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      return UNKNOWN;
    }
  }

  /** Un compte est utilisable uniquement s'il est explicitement {@link #ACTIVE}. */
  public boolean allowsAccess() {
    return this == ACTIVE;
  }
}
