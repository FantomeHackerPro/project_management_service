package fr.ece.project_management_service.integration.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Binding des propriétés d'intégration et application de valeurs par défaut sûres (BP-041/042). */
class IntegrationPropertiesTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(IntegrationConfig.class)
          .withBean(
              Validator.class, () -> Validation.buildDefaultValidatorFactory().getValidator());

  @Test
  void appliesSafeDefaultsWhenNoPropertyIsSet() {
    runner.run(
        context -> {
          IntegrationProperties properties = context.getBean(IntegrationProperties.class);
          assertThat(properties.security().mode()).isEqualTo(IntegrationProperties.MODE_STUB);
          assertThat(properties.security().stubDecision()).isEqualTo("DENY");
          assertThat(properties.identity().mode()).isEqualTo(IntegrationProperties.MODE_STUB);
          assertThat(properties.identity().stubStatus()).isEqualTo("INACTIVE");
          assertThat(properties.clientCredentials().scopes()).isEmpty();
          assertThat(properties.resilience().maxAttempts()).isEqualTo(3);
        });
  }

  @Test
  void clampsInvalidResilienceValues() {
    runner
        .withPropertyValues(
            "app.integration.resilience.max-attempts=0",
            "app.integration.resilience.failure-rate-threshold=250",
            "app.integration.resilience.sliding-window-size=0",
            "app.integration.resilience.wait-duration=200ms")
        .run(
            context -> {
              IntegrationProperties.Resilience resilience =
                  context.getBean(IntegrationProperties.class).resilience();
              assertThat(resilience.maxAttempts()).isEqualTo(1);
              assertThat(resilience.failureRateThreshold()).isEqualTo(50f);
              assertThat(resilience.slidingWindowSize()).isEqualTo(10);
              assertThat(resilience.waitDuration()).isEqualTo(Duration.ofMillis(200));
            });
  }
}
