package fr.ece.project_management_service.integration.security;

import java.util.Locale;

/**
 * Décision d'autorisation rendue par Security Service (SEC-018, PMS §8.2).
 *
 * <p>Toute valeur absente, inconnue ou illisible est interprétée comme {@link #DENY} : le PMS
 * applique un refus par défaut (« fail closed », SEC-019 / KCB-014).
 */
public enum SecurityDecision {
  ALLOW,
  DENY;

  /**
   * Convertit une valeur textuelle en décision ; toute valeur non reconnue devient {@link #DENY}.
   */
  public static SecurityDecision parse(String value) {
    if (value == null) {
      return DENY;
    }
    try {
      return valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      return DENY;
    }
  }
}
