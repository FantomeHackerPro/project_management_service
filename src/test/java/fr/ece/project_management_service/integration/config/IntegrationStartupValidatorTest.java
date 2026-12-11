package fr.ece.project_management_service.integration.config;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.configs.security.CurrentAccessToken;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Contrôle de démarrage du module {@code integration} (KC-PM-008) : le stub est autorisé sur
 * local/test, et le profil réel (staging/prod) échoue au démarrage en cas de stub ou de paramètre
 * requis manquant.
 */
class IntegrationStartupValidatorTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(IntegrationConfig.class, ValidatorConfig.class)
          .withBean(CurrentAccessToken.class)
          .withBean(MeterRegistry.class, SimpleMeterRegistry::new);

  @Test
  void allowsStubOnLocalProfile() {
    runner
        .withPropertyValues("spring.profiles.active=local")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void allowsStubOnTestProfile() {
    runner
        .withPropertyValues("spring.profiles.active=test")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void failsWhenStubOnProductionProfile() {
    runner
        .withPropertyValues("spring.profiles.active=prod")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void failsWhenStubOnStagingProfile() {
    runner
        .withPropertyValues("spring.profiles.active=staging")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void failsWhenRealModeButParametersMissing() {
    runner
        .withPropertyValues(
            "spring.profiles.active=prod",
            "app.integration.security.mode=rest",
            "app.integration.identity.mode=rest")
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void startsWhenRealModeFullyConfigured() {
    runner
        .withPropertyValues(
            "spring.profiles.active=prod",
            "app.integration.security.mode=rest",
            "app.integration.identity.mode=rest",
            "app.integration.security.base-url=https://security.local",
            "app.integration.identity.base-url=https://identity.local",
            "app.integration.client-credentials.token-uri=https://keycloak.local/token",
            "app.integration.client-credentials.client-id=pms",
            "app.integration.client-credentials.client-secret=s3cr3t",
            "app.integration.client-credentials.scopes=security.decide")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void failsWhenClientCredentialsArePartiallyConfiguredInAnyProfile() {
    runner
        .withPropertyValues(
            "spring.profiles.active=local",
            "app.integration.client-credentials.token-uri=https://keycloak.local/token",
            "app.integration.client-credentials.client-id=pms")
        .run(context -> assertThat(context).hasFailed());
  }

  /** Fournit le validateur JSR-303 requis par {@code @Validated} et enregistre le contrôle. */
  @Configuration(proxyBeanMethods = false)
  static class ValidatorConfig {

    @Bean
    Validator validator() {
      return Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Bean
    IntegrationStartupValidator integrationStartupValidator(
        Environment environment, IntegrationProperties properties) {
      return new IntegrationStartupValidator(environment, properties);
    }
  }
}
