package pe.gob.bcrp.sigir.web.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.security.UsuarioAppDetailsService;
import pe.gob.bcrp.sigir.security.UsuarioAppUserDetails;
import pe.gob.bcrp.sigir.service.AutenticacionService;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AutenticacionControllerTest {

    private final AutenticacionService service = mock(AutenticacionService.class);
    private final UsuarioAppDetailsService detailsService = mock(UsuarioAppDetailsService.class);
    private final AuditEventService auditEventService = mock(AuditEventService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new AutenticacionController(service, detailsService, auditEventService)).build();
    }

    @Test
    void loginReturnsOnlySafeIdentityAndCreatesSessionContext() throws Exception {
        UsuarioApp usuario = new UsuarioApp("user@example.com", "User", "not-for-response", RolUsuario.OPERADOR);
        usuario.setId(42L);
        when(service.autenticar("user@example.com", "valid-test-password", "198.51.100.27")).thenReturn(usuario);
        UserDetails details = new UsuarioAppUserDetails(usuario);
        when(detailsService.loadUserByUsername("user@example.com")).thenReturn(details);

        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> {
                            request.setRemoteAddr("198.51.100.27");
                            return request;
                        })
                                .header("X-Forwarded-For", "192.0.2.99")
                        .contentType("application/json")
                        .content("""
                                {"email":"user@example.com","password":"valid-test-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.rol").value("OPERADOR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        var session = result.getRequest().getSession(false);
        org.assertj.core.api.Assertions.assertThat(session).isNotNull();
        org.assertj.core.api.Assertions.assertThat(session.getAttribute(
                org.springframework.security.web.context.HttpSessionSecurityContextRepository
                        .SPRING_SECURITY_CONTEXT_KEY)).isNotNull();
        verify(service).autenticar("user@example.com", "valid-test-password", "198.51.100.27");
    }

    @Test
    void badCredentialsHaveOneGenericUnauthorizedResponse() throws Exception {
        when(service.autenticar(any(), any(), any())).thenThrow(new BadCredentialsException("private detail"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"email":"unknown@example.com","password":"wrong-test-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"))
                .andExpect(jsonPath("$.detail").doesNotExist());
    }

    @Test
    void loginAuditFailureReturnsServerErrorWithoutCreatingSession() throws Exception {
        when(service.autenticar(any(), any(), any()))
                .thenThrow(new DataIntegrityViolationException("audit unavailable"));

        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"email":"user@example.com","password":"valid-test-password"}
                                """))
                .andExpect(status().isInternalServerError())
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
        verify(service).autenticar("user@example.com", "valid-test-password", "127.0.0.1");
    }

    @Test
    void logoutAuditFailureDoesNotRestoreInvalidatedSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        request.setRemoteAddr("198.51.100.27");
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "user@example.com", null, new UsuarioAppUserDetails(
                        new UsuarioApp("user@example.com", "User", "hash", RolUsuario.OPERADOR)).getAuthorities());
        doThrow(new DataIntegrityViolationException("audit unavailable"))
                .when(auditEventService).registrar(any(), any(), any(), any(), any(), any(), any());

        var result = new AutenticacionController(service, detailsService, auditEventService)
                .logout(request, response, authentication);

        assertThat(result.getStatusCode().value()).isEqualTo(500);
        assertThat(session.isInvalid()).isTrue();
        verify(auditEventService).registrar(
                eq(pe.gob.bcrp.sigir.domain.enums.AuditEventType.LOGOUT),
                eq(pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome.SUCCESS),
                eq(new pe.gob.bcrp.sigir.service.audit.AuditActor("user@example.com", "OPERADOR")),
                eq("USER"),
                isNull(),
                eq("198.51.100.27"),
                eq(Map.of()));
    }
}
