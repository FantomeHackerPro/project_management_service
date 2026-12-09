package fr.ece.project_management_service.integration.resilience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.ece.project_management_service.integration.config.IntegrationProperties;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Politique de résilience des appels sortants : retry + circuit breaker (BP-040 / PMS-NFR-006). */
class ResilienceExecutorTest {

  private static IntegrationProperties.Resilience resilience(
      int maxAttempts, int window, float threshold) {
    return new IntegrationProperties.Resilience(
        maxAttempts,
        Duration.ofMillis(1),
        threshold,
        window,
        Duration.ofSeconds(1),
        Duration.ofMillis(500),
        Duration.ofMillis(500));
  }

  @Test
  void retriesUntilSuccess() {
    ResilienceExecutor executor = ResilienceExecutor.from("retryTest", resilience(3, 10, 50f));
    AtomicInteger calls = new AtomicInteger();

    String result =
        executor.execute(
            () -> {
              if (calls.incrementAndGet() < 3) {
                throw new IllegalStateException("transitoire");
              }
              return "ok";
            });

    assertThat(result).isEqualTo("ok");
    assertThat(calls).hasValue(3);
  }

  @Test
  void opensCircuitAfterRepeatedFailures() {
    ResilienceExecutor executor = ResilienceExecutor.from("circuitTest", resilience(1, 2, 50f));
    Supplier<String> failing =
        () -> {
          throw new IllegalStateException("indisponible");
        };

    assertThatThrownBy(() -> executor.execute(failing)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> executor.execute(failing)).isInstanceOf(IllegalStateException.class);

    assertThatThrownBy(() -> executor.execute(failing))
        .isInstanceOf(CallNotPermittedException.class);
  }
}
