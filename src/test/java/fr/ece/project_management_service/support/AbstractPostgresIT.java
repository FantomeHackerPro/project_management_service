package fr.ece.project_management_service.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base des tests d'intégration utilisant une instance PostgreSQL réelle (Testcontainers).
 *
 * <p>Un conteneur unique est démarré une fois par JVM et partagé par toutes les classes de test
 * afin de limiter le coût de démarrage, tout en exerçant les migrations Flyway sur un PostgreSQL
 * réel.
 */
public abstract class AbstractPostgresIT {

  protected static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:17-alpine");

  static {
    POSTGRES.start();
  }

  @DynamicPropertySource
  static void datasourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    // Chaque classe d'IT conserve son propre contexte Spring (config JWT dédiée) et donc son
    // propre pool Hikari : on borne sa taille pour ne pas épuiser les connexions du conteneur
    // PostgreSQL partagé (max_connections) lorsque plusieurs contextes restent en cache.
    registry.add("spring.datasource.hikari.maximum-pool-size", () -> "2");
    registry.add("spring.datasource.hikari.minimum-idle", () -> "0");
  }
}
