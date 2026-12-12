package pe.gob.bcrp.sigir.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AutenticacionServiceTest {

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final UsuarioAppRepository repository = mock(UsuarioAppRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AuditEventService auditEventService = mock(AuditEventService.class);
    private final AutenticacionService service =
            new AutenticacionService(authenticationManager, repository, encoder, auditEventService);

    @Test
    void loginNormalizesEmailAndReturnsThePersistedIdentity() {
        UsuarioApp usuario = new UsuarioApp("person@example.com", "Person", "hash", RolUsuario.SUPERVISOR);
        usuario.setId(42L);
        when(repository.findByEmail("person@example.com")).thenReturn(Optional.of(usuario));

        assertThat(service.autenticar(" Person@Example.com ", "test-password", "203.0.113.8")).isSameAs(usuario);
        verify(authenticationManager).authenticate(argThat(token ->
                "person@example.com".equals(token.getName())
                        && "test-password".equals(token.getCredentials())));
        verify(auditEventService).registrar(
                AuditEventType.LOGIN_SUCCESS,
                AuditEventOutcome.SUCCESS,
                new AuditActor("person@example.com", "SUPERVISOR"),
                "USER",
                "42",
                "203.0.113.8",
                Map.of());
    }

    @Test
    void failedLoginRecordsNormalizedAttemptedIdentityAndIpBeforeRethrowing() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("private detail"));

        assertThatThrownBy(() -> service.autenticar(" Person@Example.com ", "test-password", "203.0.113.8"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("private detail");

        verify(auditEventService).registrar(
                AuditEventType.LOGIN_FAILURE,
                AuditEventOutcome.FAILURE,
                new AuditActor("person@example.com", null),
                "USER",
                null,
                "203.0.113.8",
                Map.of());
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void missingEmailUsesBoundedNonEmptyAuditActor() {
        assertThatThrownBy(() -> service.autenticar(" ", "test-password", "203.0.113.8"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(auditEventService).registrar(
                AuditEventType.LOGIN_FAILURE,
                AuditEventOutcome.FAILURE,
                new AuditActor("UNKNOWN_LOGIN", null),
                "USER",
                null,
                "203.0.113.8",
                Map.of());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void failedLoginAuditErrorsAreNotConvertedToAuthenticationFailures() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("private detail"));
        org.springframework.dao.DataIntegrityViolationException persistenceFailure =
                new org.springframework.dao.DataIntegrityViolationException("audit unavailable");
        doThrow(persistenceFailure).when(auditEventService).registrar(
                eq(AuditEventType.LOGIN_FAILURE),
                eq(AuditEventOutcome.FAILURE),
                any(AuditActor.class),
                eq("USER"),
                isNull(),
                eq("203.0.113.8"),
                eq(Map.of()));

        assertThatThrownBy(() -> service.autenticar("user@example.com", "wrong-password", "203.0.113.8"))
                .isSameAs(persistenceFailure)
                .isNotInstanceOf(BadCredentialsException.class);
    }

    @Test
    void passwordChangeVerifiesCurrentPasswordAndStoresOnlyTheNewHash() {
        UsuarioApp usuario = new UsuarioApp(
                "person@example.com", "Person", encoder.encode("temporary-password"), RolUsuario.OPERADOR);
        usuario.setId(5L);
        usuario.setDebeCambiarPassword(true);
        when(repository.findById(5L)).thenReturn(Optional.of(usuario));
        when(repository.save(any(UsuarioApp.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UsuarioApp actualizado = service.cambiarPassword(5L, "temporary-password", "a-strong-password-12");

        assertThat(encoder.matches("a-strong-password-12", actualizado.getPasswordHash())).isTrue();
        assertThat(actualizado.isDebeCambiarPassword()).isFalse();
        verify(repository).save(usuario);
        verify(auditEventService).registrar(
                AuditEventType.PASSWORD_CHANGED,
                AuditEventOutcome.SUCCESS,
                new AuditActor("person@example.com", "OPERADOR"),
                "USER",
                "5",
                null,
                Map.of());
    }

    @Test
    void passwordChangeRejectsWrongCurrentPasswordAndShortReplacement() {
        UsuarioApp usuario = new UsuarioApp(
                "person@example.com", "Person", encoder.encode("temporary-password"), RolUsuario.OPERADOR);
        usuario.setId(5L);
        when(repository.findById(5L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.cambiarPassword(5L, "wrong-password", "new-password-long"))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> service.cambiarPassword(5L, "temporary-password", "short"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }
}
