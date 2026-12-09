package fr.ece.project_management_service.integration.resilience;

import fr.ece.project_management_service.integration.config.IntegrationProperties;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.util.function.Supplier;

/**
 * Applique la politique de résilience des appels sortants : <strong>retry</strong> (tentatives
 * successives) enveloppant un <strong>circuit breaker</strong> (BP-040 / PMS-NFR-006).
 *
 * <p>Les délais (timeouts) sont portés par la fabrique de requêtes HTTP sous-jacente. Combiné au «
 * fail closed » des clients, l'ouverture du circuit (ou le dépassement de délai) conduit au refus
 * de l'opération protégée.
 */
public final class ResilienceExecutor {

  private final CircuitBreaker circuitBreaker;
  private final Retry retry;

  private ResilienceExecutor(CircuitBreaker circuitBreaker, Retry retry) {
    this.circuitBreaker = circuitBreaker;
    this.retry = retry;
  }

  /** Construit un exécuteur nommé à partir de la configuration applicative. */
  public static ResilienceExecutor from(String name, IntegrationProperties.Resilience config) {
    CircuitBreakerConfig circuitBreakerConfig =
        CircuitBreakerConfig.custom()
            .failureRateThreshold(config.failureRateThreshold())
            .slidingWindowSize(config.slidingWindowSize())
            .minimumNumberOfCalls(config.slidingWindowSize())
            .waitDurationInOpenState(config.openStateDuration())
            .build();
    RetryConfig retryConfig =
        RetryConfig.custom()
            .maxAttempts(config.maxAttempts())
            .waitDuration(config.waitDuration())
            .ignoreExceptions(CallNotPermittedException.class)
            .build();
    return new ResilienceExecutor(
        CircuitBreaker.of(name, circuitBreakerConfig), Retry.of(name, retryConfig));
  }

  /**
   * Exécute l'appel avec retry + circuit breaker ; l'état courant du circuit est consulté à chaque
   * tentative.
   */
  public <T> T execute(Supplier<T> supplier) {
    Supplier<T> decorated =
        Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, supplier));
    return decorated.get();
  }
}
