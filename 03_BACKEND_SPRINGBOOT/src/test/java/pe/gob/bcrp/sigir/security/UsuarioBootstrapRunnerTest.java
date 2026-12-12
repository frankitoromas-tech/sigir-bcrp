package pe.gob.bcrp.sigir.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioBootstrapRunnerTest {

    private final UsuarioAppRepository repository = mock(UsuarioAppRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void createsHashedAdminOnlyWhenAccountStoreIsEmpty() {
        when(repository.count()).thenReturn(0L);
        MockEnvironment environment = new MockEnvironment()
                .withProperty("SIGIR_BOOTSTRAP_ADMIN_EMAIL", "  ADMIN@example.com ")
                .withProperty("SIGIR_BOOTSTRAP_ADMIN_PASSWORD", "test-only-bootstrap-password");
        UsuarioBootstrapRunner runner = new UsuarioBootstrapRunner(repository, encoder, environment);

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(repository).save(any(UsuarioApp.class));
        org.mockito.ArgumentCaptor<UsuarioApp> saved = org.mockito.ArgumentCaptor.forClass(UsuarioApp.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getValue().getRol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(encoder.matches("test-only-bootstrap-password", saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().isDebeCambiarPassword()).isFalse();
    }

    @Test
    void existingAccountsAreNotResetOrDuplicated() {
        when(repository.count()).thenReturn(1L);
        UsuarioBootstrapRunner runner = new UsuarioBootstrapRunner(
                repository, encoder, new MockEnvironment());

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(repository, never()).save(any());
    }

    @Test
    void emptyStoreWithoutBootstrapConfigurationFailsExplicitly() {
        when(repository.count()).thenReturn(0L);
        UsuarioBootstrapRunner runner = new UsuarioBootstrapRunner(
                repository, encoder, new MockEnvironment());

        assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments(new String[0])))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SIGIR_BOOTSTRAP_ADMIN_EMAIL")
                .hasMessageContaining("SIGIR_BOOTSTRAP_ADMIN_PASSWORD");
        verify(repository, never()).save(any());
    }
}
