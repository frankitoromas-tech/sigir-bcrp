package pe.gob.bcrp.sigir.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class AuditEventsPostgresMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:15-alpine");

    @Test
    void postgresqlMigrationCreatesAppendOnlyAuditEvents() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration", "classpath:db/vendor/postgresql")
                .load()
                .migrate();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        Long eventId = jdbcTemplate.queryForObject(
                "INSERT INTO audit_events (event_type, outcome, actor_identifier) "
                        + "VALUES ('LOGIN_SUCCESS', 'SUCCESS', 'auditor@example.com') RETURNING id",
                Long.class);

        Long solicitudId = jdbcTemplate.queryForObject("""
                INSERT INTO solicitudes_usuarios (email, nombre, password_hash)
                VALUES ('signup@example.test', 'Usuario de prueba', 'test-hash') RETURNING id
                """, Long.class);
        assertThat(solicitudId).isNotNull();
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO solicitudes_usuarios (email, nombre, password_hash)
                VALUES ('signup@example.test', 'Duplicado', 'test-hash')
                """)).isInstanceOf(DataAccessException.class);
        assertThat(eventId).isNotNull();
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE audit_events SET outcome = 'FAILURE' WHERE id = ?", eventId))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM audit_events WHERE id = ?", eventId))
                .isInstanceOf(DataAccessException.class);
    }
}
