package fr.ece.project_management_service.enums;

import java.util.Locale;
import java.util.Optional;

/** Décision renvoyée par le Security Service (PRD §6.3 / §11). */
public enum Decision {
  ALLOW,
  DENY;

  /**
   * Interprète <strong>strictement</strong> la valeur renvoyée par Security (PRD §11).
   *
   * <p>Seules les valeurs {@code ALLOW} et {@code DENY} (espaces et casse ignorés) sont reconnues.
   * Toute autre valeur — absente, vide ou inconnue — donne un {@link Optional#empty()} : la réponse
   * est considérée comme invalide et n'autorise jamais l'opération (SEC-INT-F-006 / F-008).
   *
   * @param value valeur brute du champ {@code decision} de la réponse
   * @return la décision reconnue, ou vide si la valeur n'appartient pas au contrat
   */
  public static Optional<Decision> fromValue(String value) {
    if (value == null) {
      return Optional.empty();
    }
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (Decision decision : values()) {
      if (decision.name().equals(normalized)) {
        return Optional.of(decision);
      }
    }
    return Optional.empty();
  }
}
