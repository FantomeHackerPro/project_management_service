package fr.ece.project_management_service.configs.logging;

import org.slf4j.MDC;

/**
 * Accès à l'identifiant de corrélation courant, propagé via le MDC de SLF4J.
 *
 * <p>L'identifiant est posé par {@code CorrelationIdFilter} au début de chaque requête et retiré à
 * la fin. Toute réponse d'erreur et tout log structuré peuvent ainsi être corrélés (BP-036).
 */
public final class CorrelationId {

  /** Clé MDC utilisée pour l'identifiant de corrélation. */
  public static final String MDC_KEY = "correlationId";

  /** Valeur renvoyée lorsqu'aucun identifiant n'est disponible. */
  public static final String NONE = "-";

  private CorrelationId() {}

  /** Renvoie l'identifiant de corrélation courant, ou {@link #NONE} s'il est absent. */
  public static String current() {
    String value = MDC.get(MDC_KEY);
    return value == null || value.isBlank() ? NONE : value;
  }
}
