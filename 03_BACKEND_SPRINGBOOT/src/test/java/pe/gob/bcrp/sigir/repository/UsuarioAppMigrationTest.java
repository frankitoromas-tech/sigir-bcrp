package pe.gob.bcrp.sigir.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsuarioAppMigrationTest {

    @Test
    void migrationCreatesUserTablesAndPreservesExistingBusinessTables() throws Exception {
        String databaseName = "usuario_migration_" + UUID.randomUUID().toString().replace("-", "");
        String url = "jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE incidentes (id BIGINT PRIMARY KEY, marcador VARCHAR(40))");
            statement.execute("INSERT INTO incidentes (id, marcador) VALUES (1, 'preserved')");
        }

        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load()
                .migrate();

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            try (ResultSet users = statement.executeQuery(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE LOWER(TABLE_NAME) = 'usuarios_app'")) {
                users.next();
                assertThat(users.getInt(1)).isEqualTo(1);
            }
            try (ResultSet auditEvents = statement.executeQuery(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE LOWER(TABLE_NAME) = 'audit_events'")) {
                auditEvents.next();
                assertThat(auditEvents.getInt(1)).isEqualTo(1);
            }
            statement.executeUpdate("""
                    INSERT INTO solicitudes_usuarios (email, nombre, password_hash)
                    VALUES ('pending@example.test', 'Sample', 'test-hash')
                    """);
            assertThatThrownBy(() -> statement.executeUpdate("""
                    INSERT INTO solicitudes_usuarios (email, nombre, password_hash)
                    VALUES ('pending@example.test', 'Duplicate', 'test-hash')
                    """)).isInstanceOf(SQLException.class);
            assertThatThrownBy(() -> statement.executeUpdate("""
                    INSERT INTO solicitudes_usuarios (email, nombre, password_hash)
                    VALUES ('UPPERCASE@example.test', 'Unnormalized', 'test-hash')
                    """)).isInstanceOf(SQLException.class);
            try (ResultSet existing = statement.executeQuery("SELECT marcador FROM incidentes WHERE id = 1")) {
                assertThat(existing.next()).isTrue();
                assertThat(existing.getString(1)).isEqualTo("preserved");
            }
        }
    }
}
