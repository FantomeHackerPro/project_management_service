package fr.ece.project_management_service.configs.properties;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.configs.security.CorsProperties;
import fr.ece.project_management_service.configs.security.JwtProperties;
import fr.ece.project_management_service.configs.security.SecurityProperties;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Vérifie le binding et la validation au démarrage des propriétés typées (PMS-NFR-008 / BP-041 /
 * BP-042) : une propriété obligatoire absente ou vide doit faire échouer le contexte.
 */
class ConfigValidationTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(PropertiesConfig.class)
          .withBean(
              Validator.class, () -> Validation.buildDefaultValidatorFactory().getValidator());

  @Test
  void bindsValidJwtPropertiesAndAppliesDefaults() {
    runner
        .withPropertyValues(
            "app.security.jwt.issuer=https://keycloak.local/realms/aspen",
            "app.security.jwt.audience=aspen-project-api",
            "app.security.jwt.jwk-set-uri=https://keycloak.local/realms/aspen/certs")
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              JwtProperties jwt = context.getBean(JwtProperties.class);
              assertThat(jwt.issuer()).isEqualTo("https://keycloak.local/realms/aspen");
              assertThat(jwt.audience()).isEqualTo("aspen-project-api");
              assertThat(context.getBean(AppProperties.class).api().version()).isEqualTo("v1");
            });
  }

  @Test
  void failsFastWhenRequiredJwtPropertyIsBlank() {
    runner
        .withPropertyValues(
            "app.security.jwt.issuer=",
            "app.security.jwt.audience=aspen-project-api",
            "app.security.jwt.jwk-set-uri=https://keycloak.local/realms/aspen/certs")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void bindsSecurityHardeningPropertiesWithSafeDefaults() {
    withRequiredJwtProperties()
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              SecurityProperties security = context.getBean(SecurityProperties.class);
              assertThat(security.isRequireHttps()).isFalse();
              assertThat(security.hstsMaxAgeSeconds())
                  .isEqualTo(SecurityProperties.DEFAULT_HSTS_MAX_AGE_SECONDS);
              assertThat(context.getBean(CorsProperties.class).allowedOrigins()).isEmpty();
            });
  }

  @Test
  void bindsSecurityHardeningOverrides() {
    withRequiredJwtProperties()
        .withPropertyValues(
            "app.security.require-https=true",
            "app.security.hsts-max-age-seconds=600",
            "app.security.cors.allowed-origins[0]=https://app.example.com")
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context.getBean(SecurityProperties.class).isRequireHttps()).isTrue();
              assertThat(context.getBean(SecurityProperties.class).hstsMaxAgeSeconds())
                  .isEqualTo(600L);
              assertThat(context.getBean(CorsProperties.class).allowedOrigins())
                  .containsExactly("https://app.example.com");
            });
  }

  private ApplicationContextRunner withRequiredJwtProperties() {
    return runner.withPropertyValues(
        "app.security.jwt.issuer=https://keycloak.local/realms/aspen",
        "app.security.jwt.audience=aspen-project-api",
        "app.security.jwt.jwk-set-uri=https://keycloak.local/realms/aspen/certs");
  }
}
