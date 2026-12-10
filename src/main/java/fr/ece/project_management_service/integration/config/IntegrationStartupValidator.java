package fr.ece.project_management_service.integration.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Contrôle de démarrage dédié du module {@code integration} (KC-PM-008).
 *
 * <p>Le mode <strong>stub</strong> n'est autorisé que sur les profils explicitement listés dans
 * {@link #STUB_ALLOWED_PROFILES} (local, test). Sur tout autre profil (staging, prod, …), le
 * démarrage <strong>échoue</strong> si un client est en stub ou si un paramètre requis est absent :
 * aucune valeur par défaut permissive n'est tolérée hors local/test.
 *
 * <p>Complète la validation {@code @Validated} de {@link IntegrationProperties} (cohérence interne)
 * par un contrôle dépendant du profil d'exécution.
 */
@Component
public class IntegrationStartupValidator implements InitializingBean {

  /** Profils sur lesquels le mode stub est explicitement autorisé (défaut documenté). */
  public static final Set<String> STUB_ALLOWED_PROFILES = Set.of("local", "test");

  private final Environment environment;
  private final IntegrationProperties properties;

  public IntegrationStartupValidator(Environment environment, IntegrationProperties properties) {
    this.environment = environment;
    this.properties = properties;
  }

  @Override
  public void afterPropertiesSet() {
    List<String> problems = verify(profileNames());
    if (!problems.isEmpty()) {
      throw new IllegalStateException(
          "Configuration d'intégration invalide pour le profil courant (KC-PM-008) : "
              + String.join(" ; ", problems));
    }
  }

  /**
   * Vérifie la configuration d'intégration ; retourne la liste des problèmes (vide si conforme).
   * Exposé pour les tests, sans dépendance au contexte Spring.
   */
  List<String> verify(String[] profiles) {
    if (stubAllowed(profiles)) {
      return List.of();
    }
    List<String> problems = new ArrayList<>();
    requireRestMode(problems, "app.integration.security.mode", properties.security().mode());
    requireRestMode(problems, "app.integration.identity.mode", properties.identity().mode());
    requireNotBlank(problems, "app.integration.security.base-url", properties.security().baseUrl());
    requireNotBlank(problems, "app.integration.identity.base-url", properties.identity().baseUrl());
    requireNotBlank(
        problems,
        "app.integration.client-credentials.token-uri",
        properties.clientCredentials().tokenUri());
    requireNotBlank(
        problems,
        "app.integration.client-credentials.client-id",
        properties.clientCredentials().clientId());
    requireNotBlank(
        problems,
        "app.integration.client-credentials.client-secret",
        properties.clientCredentials().clientSecret());
    if (properties.clientCredentials().scopes().isEmpty()) {
      problems.add("app.integration.client-credentials.scopes doit définir au moins un scope");
    }
    return problems;
  }

  private void requireRestMode(List<String> problems, String key, String mode) {
    if (!IntegrationProperties.MODE_REST.equalsIgnoreCase(mode)) {
      problems.add(
          key
              + " doit valoir '"
              + IntegrationProperties.MODE_REST
              + "' hors profils "
              + STUB_ALLOWED_PROFILES
              + " (stub interdit)");
    }
  }

  private static void requireNotBlank(List<String> problems, String key, String value) {
    if (value == null || value.isBlank()) {
      problems.add(key + " est requis");
    }
  }

  /** Profils effectifs : profils actifs, ou profils par défaut si aucun n'est actif. */
  private String[] profileNames() {
    String[] active = environment.getActiveProfiles();
    return active.length > 0 ? active : environment.getDefaultProfiles();
  }

  static boolean stubAllowed(String[] profiles) {
    return Arrays.stream(profiles)
        .map(profile -> profile.toLowerCase(Locale.ROOT))
        .anyMatch(STUB_ALLOWED_PROFILES::contains);
  }
}
