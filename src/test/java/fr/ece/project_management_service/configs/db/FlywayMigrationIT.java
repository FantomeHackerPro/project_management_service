package fr.ece.project_management_service.configs.db;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.support.AbstractPostgresIT;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Vérifie l'exécution des migrations Flyway sur un PostgreSQL réel (BP-022 / plan L1). */
@SpringBootTest
@ActiveProfiles("test")
class FlywayMigrationIT extends AbstractPostgresIT {

  @Autowired private Flyway flyway;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void allMigrationsAppliedSuccessfully() {
    assertThat(flyway.info().current()).isNotNull();
    assertThat(flyway.info().current().getState()).isEqualTo(MigrationState.SUCCESS);
    assertThat(flyway.info().pending()).isEmpty();
  }

  @Test
  void pgcryptoExtensionIsInstalled() {
    Boolean installed =
        jdbcTemplate.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'pgcrypto')", Boolean.class);
    assertThat(installed).isTrue();
  }
}
