package pe.gob.bcrp.sigir.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuario-app-repository;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UsuarioAppRepositoryTest {

    @Autowired
    private UsuarioAppRepository repository;

    @Test
    void persistsNormalizedAccountRoleFlagsAndCreationTime() {
        UsuarioApp usuario = new UsuarioApp("  Admin@Example.com ", "Admin", "$2a$hash", RolUsuario.ADMIN);

        UsuarioApp guardado = repository.saveAndFlush(usuario);
        UsuarioApp recargado = repository.findByEmail("admin@example.com").orElseThrow();

        assertThat(recargado.getId()).isEqualTo(guardado.getId());
        assertThat(recargado.getEmail()).isEqualTo("admin@example.com");
        assertThat(recargado.getRol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(recargado.isActivo()).isTrue();
        assertThat(recargado.isDebeCambiarPassword()).isFalse();
        assertThat(recargado.getCreadoEn()).isNotNull();
        assertThat(repository.existsByEmail("admin@example.com")).isTrue();
    }

    @Test
    void normalizedEmailIsUnique() {
        repository.saveAndFlush(new UsuarioApp("user@example.com", "First", "hash", RolUsuario.OPERADOR));

        assertThatThrownBy(() -> repository.saveAndFlush(
                new UsuarioApp(" USER@example.com ", "Second", "hash", RolUsuario.AUDITOR)))
                .isInstanceOf(RuntimeException.class);
    }
}
