package fr.ece.project_management_service.configs.logging;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Convertisseur Logback qui masque les secrets dans le message journalisé (SEC-014 / KC-PM-010, PMS
 * §15).
 *
 * <p>Défense en profondeur : même si une valeur sensible (jeton Bearer, JWT, {@code client_secret},
 * mot de passe, clé d'API…) venait à être interpolée dans un message de log — par exemple via le
 * message d'une exception d'un client HTTP —, elle est remplacée par {@value #MASK} avant écriture.
 * Aucun jeton ni secret ne doit apparaître en clair dans les logs.
 *
 * <p>Enregistré sous le mot-clé {@code %maskedMsg} par {@code logback-spring.xml}.
 */
public class MaskingConverter extends ClassicConverter {

  /** Valeur de remplacement des secrets détectés. */
  public static final String MASK = "***";

  /** En-tête {@code Authorization} : masque sa valeur, en conservant le schéma {@code Bearer}. */
  private static final Pattern AUTHORIZATION_HEADER =
      Pattern.compile(
          "(?i)(authorization\\s*[\"']?\\s*[:=]\\s*[\"']?\\s*(?:bearer\\s+)?)([^\\s,;\"'&}]+)");

  /** Jeton précédé du schéma {@code Bearer} (en-tête {@code Authorization}). */
  private static final Pattern BEARER = Pattern.compile("(?i)(Bearer\\s+)([A-Za-z0-9._~+/=-]+)");

  /** JWT compact : trois segments base64url séparés par des points. */
  private static final Pattern JWT =
      Pattern.compile("eyJ[A-Za-z0-9_-]*\\.[A-Za-z0-9_-]*\\.[A-Za-z0-9_-]*");

  /** Affectations {@code clé=valeur} ou {@code "clé":"valeur"} de champs sensibles. */
  private static final Pattern SECRET_ASSIGNMENT =
      Pattern.compile(
          "(?i)((?:client[_-]?secret|password|passwd|secret|access[_-]?token|refresh[_-]?token"
              + "|id[_-]?token|api[_-]?key|credential)\\s*[\"']?\\s*[:=]\\s*[\"']?)"
              + "([^\\s,;\"'&}]+)");

  private static final List<Pattern> PATTERNS =
      List.of(AUTHORIZATION_HEADER, BEARER, JWT, SECRET_ASSIGNMENT);

  @Override
  public String convert(ILoggingEvent event) {
    return mask(event.getFormattedMessage());
  }

  /**
   * Masque les secrets présents dans {@code message}.
   *
   * @param message message déjà formaté (peut être {@code null})
   * @return le message avec tout secret remplacé par {@value #MASK}, ou {@code message} inchangé
   */
  public static String mask(String message) {
    if (message == null || message.isEmpty()) {
      return message;
    }
    String masked = message;
    masked = AUTHORIZATION_HEADER.matcher(masked).replaceAll("$1" + MASK);
    masked = BEARER.matcher(masked).replaceAll("$1" + MASK);
    masked = JWT.matcher(masked).replaceAll(MASK);
    masked = SECRET_ASSIGNMENT.matcher(masked).replaceAll("$1" + MASK);
    return masked;
  }
}
