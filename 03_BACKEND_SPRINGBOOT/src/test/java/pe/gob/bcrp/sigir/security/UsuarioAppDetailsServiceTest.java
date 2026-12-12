package pe.gob.bcrp.sigir.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class UsuarioAppDetailsServiceTest {

    private final UsuarioAppRepository repository = mock(UsuarioAppRepository.class);
    private final UsuarioAppDetailsService service = new UsuarioAppDetailsService(repository);

    @Test
    void normalizesEmailAndMapsOnlyThePersistedRole() {
        UsuarioApp usuario = new UsuarioApp("user@example.com", "User", "bcrypt-hash", RolUsuario.AUDITOR);
        when(repository.findByEmail("user@example.com")).thenReturn(Optional.of(usuario));

        UsuarioAppUserDetails details = (UsuarioAppUserDetails) service.loadUserByUsername(" User@Example.com ");

        verify(repository).findByEmail("user@example.com");
        assertThat(details.getUsername()).isEqualTo("user@example.com");
        assertThat(details.getPassword()).isEqualTo("bcrypt-hash");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_AUDITOR");
    }

    @Test
    void rejectsInactiveAndMissingUsers() {
        UsuarioApp inactive = new UsuarioApp("disabled@example.com", "Disabled", "hash", RolUsuario.OPERADOR);
        inactive.setActivo(false);
        when(repository.findByEmail("disabled@example.com")).thenReturn(Optional.of(inactive));
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("disabled@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThatThrownBy(() -> service.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
