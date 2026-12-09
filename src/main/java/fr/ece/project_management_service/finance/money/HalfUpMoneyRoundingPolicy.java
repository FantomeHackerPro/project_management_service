package fr.ece.project_management_service.finance.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * Implémentation <strong>provisoire et remplaçable</strong> de {@link MoneyRoundingPolicy}
 * (OQ-008).
 *
 * <p>Règle retenue par défaut : précision de <strong>2 décimales</strong>, arrondi <strong>
 * HALF_UP</strong> (arrondi commercial « au plus proche, supérieur à égalité »). Ces valeurs sont
 * alignées sur le stockage {@code numeric(18,2)} du modèle relationnel.
 */
@Component
public class HalfUpMoneyRoundingPolicy implements MoneyRoundingPolicy {

  /** Précision monétaire par défaut (2 décimales). */
  public static final int DEFAULT_SCALE = 2;

  @Override
  public BigDecimal round(BigDecimal amount) {
    if (amount == null) {
      throw new IllegalArgumentException("Le montant à arrondir est obligatoire.");
    }
    return amount.setScale(DEFAULT_SCALE, RoundingMode.HALF_UP);
  }
}
