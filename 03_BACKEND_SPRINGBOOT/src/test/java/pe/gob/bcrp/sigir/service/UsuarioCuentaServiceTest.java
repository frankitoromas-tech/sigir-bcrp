package pe.gob.bcrp.sigir.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.dto.usuarios.CrearUsuarioRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioCuentaServiceTest {

    private final UsuarioAppRepository repository = mock(UsuarioAppRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AuditEventService auditEventService = mock(AuditEventService.class);
    private final UsuarioCuentaService service = new UsuarioCuentaService(repository, encoder, auditEventService);

    @Test
    void createsNormalizedAccountsForEverySupportedRoleWithOneTimePasswordHash() {
        when(repository.existsByEmail(any())).thenReturn(false);
        when(repository.saveAndFlush(any(UsuarioApp.class))).thenAnswer(invocation -> {
            UsuarioApp saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        for (RolUsuario role : RolUsuario.values()) {
            clearInvocations(auditEventService);
            var created = service.crearUsuario(
                    new CrearUsuarioRequest(" New.User@Example.com ", " New User ", role),
                    "admin@example.com",
                    "ADMIN");
            UsuarioApp persisted = captureSavedUser();

            assertThat(created.usuario().email()).isEqualTo("new.user@example.com");
            assertThat(created.usuario().rol()).isEqualTo(role);
            assertThat(created.usuario().debeCambiarPassword()).isTrue();
            assertThat(created.passwordTemporal()).hasSize(24);
            assertThat(persisted.getPasswordHash()).isNotEqualTo(created.passwordTemporal());
            assertThat(encoder.matches(created.passwordTemporal(), persisted.getPasswordHash())).isTrue();
            assertThat(persisted.getCreadoPor()).isEqualTo("admin@example.com");
            verify(auditEventService).registrar(
                    AuditEventType.USER_CREATED,
                    AuditEventOutcome.SUCCESS,
                    new AuditActor("admin@example.com", "ADMIN"),
                    "USER",
                    "42",
                    null,
                    Map.of("email", "new.user@example.com", "role", role.name()));
        }
    }

    @Test
    void duplicateEmailIsRejectedBeforeGeneratingAnAccount() {
        when(repository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.crearUsuario(
                new CrearUsuarioRequest(" Existing@example.com ", "Existing", RolUsuario.OPERADOR),
                "admin@example.com",
                "ADMIN"))
                .isInstanceOf(UsuarioCuentaService.CorreoDuplicadoException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void auditDataIntegrityFailureIsNotTranslatedToDuplicateEmail() {
        when(repository.existsByEmail("new.user@example.com")).thenReturn(false);
        when(repository.saveAndFlush(any(UsuarioApp.class))).thenAnswer(invocation -> {
            UsuarioApp saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });
        DataIntegrityViolationException persistenceFailure =
                new DataIntegrityViolationException("audit unavailable");
        doThrow(persistenceFailure).when(auditEventService).registrar(
                eq(AuditEventType.USER_CREATED),
                eq(AuditEventOutcome.SUCCESS),
                any(AuditActor.class),
                eq("USER"),
                eq("42"),
                isNull(),
                eq(Map.of("email", "new.user@example.com", "role", "OPERADOR")));

        assertThatThrownBy(() -> service.crearUsuario(
                new CrearUsuarioRequest(" New.User@Example.com ", "New User", RolUsuario.OPERADOR),
                "admin@example.com",
                "ADMIN"))
                .isSameAs(persistenceFailure)
                .isNotInstanceOf(UsuarioCuentaService.CorreoDuplicadoException.class);
    }

    private UsuarioApp captureSavedUser() {
        org.mockito.ArgumentCaptor<UsuarioApp> captor = org.mockito.ArgumentCaptor.forClass(UsuarioApp.class);
        verify(repository, atLeastOnce()).saveAndFlush(captor.capture());
        return captor.getValue();
    }
}
