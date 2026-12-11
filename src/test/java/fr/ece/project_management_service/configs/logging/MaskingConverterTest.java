package fr.ece.project_management_service.configs.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/**
 * Tests de non-fuite des secrets dans les logs (SEC-014 / KC-PM-010, PMS §15).
 *
 * <p>Vérifie que {@link MaskingConverter} masque les jetons Bearer, JWT et champs sensibles, et
 * qu'aucune valeur en clair n'apparaît dans le rendu final du message journalisé.
 */
class MaskingConverterTest {

  private static final String JWT =
      "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJhbGljZSJ9.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c";
  private static final String CLIENT_SECRET = "sup3r-s3cr3t-value";

  private ILoggingEvent event(String message) {
    Logger logger = (Logger) LoggerFactory.getLogger(MaskingConverterTest.class);
    return new LoggingEvent("test", logger, Level.INFO, message, null, null);
  }

  @Test
  void bearerHeaderTokenIsMasked() {
    String masked = MaskingConverter.mask("Authorization: Bearer " + JWT);

    assertThat(masked).isEqualTo("Authorization: Bearer " + MaskingConverter.MASK);
    assertThat(masked).doesNotContain(JWT);
  }

  @Test
  void bareJwtIsMasked() {
    String masked = MaskingConverter.mask("Jetons reçus : " + JWT);

    assertThat(masked).isEqualTo("Jetons reçus : " + MaskingConverter.MASK);
    assertThat(masked).doesNotContain(JWT);
  }

  @Test
  void sensitiveAssignmentsAreMasked() {
    assertThat(MaskingConverter.mask("client_secret=" + CLIENT_SECRET))
        .isEqualTo("client_secret=" + MaskingConverter.MASK);
    assertThat(MaskingConverter.mask("password=hunter2"))
        .isEqualTo("password=" + MaskingConverter.MASK);
    assertThat(MaskingConverter.mask("access_token: abcdef123456"))
        .isEqualTo("access_token: " + MaskingConverter.MASK);
  }

  @Test
  void authorizationHeaderValueIsMaskedEvenWithoutBearerScheme() {
    String masked = MaskingConverter.mask("Authorization: opaque-token-123");

    assertThat(masked).isEqualTo("Authorization: " + MaskingConverter.MASK);
    assertThat(masked).doesNotContain("opaque-token-123");
  }

  @Test
  void authorizationHeaderIsMaskedWhateverTheSeparatorOrCase() {
    String masked = MaskingConverter.mask("authorization=bearer " + JWT);

    assertThat(masked).isEqualTo("authorization=bearer " + MaskingConverter.MASK);
    assertThat(masked).doesNotContain(JWT);
  }

  @Test
  void quotedJsonSecretIsMasked() {
    String masked = MaskingConverter.mask("{\"client_secret\":\"" + CLIENT_SECRET + "\"}");

    assertThat(masked).isEqualTo("{\"client_secret\":\"" + MaskingConverter.MASK + "\"}");
    assertThat(masked).doesNotContain(CLIENT_SECRET);
  }

  @Test
  void nonSensitiveMessageIsUnchanged() {
    String message = "Projet P-123 créé pour l'organisation O-456";

    assertThat(MaskingConverter.mask(message)).isEqualTo(message);
  }

  @Test
  void nullAndEmptyAreReturnedUnchanged() {
    assertThat(MaskingConverter.mask(null)).isNull();
    assertThat(MaskingConverter.mask("")).isEmpty();
  }

  @Test
  void converterMasksFormattedEventMessage() {
    ILoggingEvent event = event("Authorization: Bearer " + JWT);

    assertThat(new MaskingConverter().convert(event))
        .isEqualTo("Authorization: Bearer " + MaskingConverter.MASK);
  }

  @Test
  void renderedMessageNeverLeaksSecret() {
    LoggerContext context = new LoggerContext();
    PatternLayout layout = new PatternLayout();
    layout.setContext(context);
    layout.getInstanceConverterMap().put("maskedMsg", MaskingConverter::new);
    layout.setPattern("%maskedMsg%n");
    layout.start();

    String rendered =
        layout.doLayout(
            event(
                "appel sortant — Authorization: Bearer "
                    + JWT
                    + ", client_secret="
                    + CLIENT_SECRET));

    assertThat(rendered)
        .contains("Bearer " + MaskingConverter.MASK)
        .contains("client_secret=" + MaskingConverter.MASK)
        .doesNotContain(JWT)
        .doesNotContain(CLIENT_SECRET);
  }
}
