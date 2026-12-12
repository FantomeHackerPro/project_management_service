package fr.ece.project_management_service.finance.money;

import java.math.BigDecimal;

/**
 * Politique monétaire (devise/précision/arrondi) du module {@code finance}.
 *
 * <p>Les règles exactes de devise, précision et arrondi ne sont pas encore validées :
 * l'implémentation par défaut est donc isolée derrière cette interface <strong>remplaçable</strong>
 * (arrondi <em>half-up</em> à 2 décimales). Toute évolution des règles métier monétaires se fait en
 * fournissant une autre implémentation, sans impacter les services appelants.
 */
public interface MoneyRoundingPolicy {

  /**
   * Normalise un montant selon la précision et l'arrondi retenus (jamais {@code null} en sortie).
   */
  BigDecimal round(BigDecimal amount);
}
