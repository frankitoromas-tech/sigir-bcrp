package pe.gob.bcrp.sigir.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.service.AutenticacionService;
import pe.gob.bcrp.sigir.service.UsuarioCuentaService;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.controller.AutenticacionController;
import pe.gob.bcrp.sigir.web.controller.UsuarioAdminController;
import pe.gob.bcrp.sigir.web.dto.auth.UsuarioSesionResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioCreadoResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioResumenResponse;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AutenticacionController.class, UsuarioAdminController.class, SecurityConfigTest.MatrixEndpoint.class
})
@Import({SecurityConfig.class, SecurityConfigTest.MatrixEndpoint.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @org.springframework.boot.test.mock.mockito.MockBean
    private AutenticacionService autenticacionService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private UsuarioCuentaService usuarioCuentaService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private UsuarioAppDetailsService usuarioAppDetailsService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private AuditEventService auditEventService;

    @Test
    void csrfIsAvailableAndRequiredForLoginAndAdminMutations() throws Exception {
        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.com\",\"password\":\"password\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/users")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"nombre\":\"New\",\"rol\":\"OPERADOR\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(autenticacionService, usuarioCuentaService);
    }

    @Test
    void loginPersistsSessionProfileAndLogoutInvalidatesIt() throws Exception {
        UsuarioApp account = new UsuarioApp("admin@example.com", "Admin", "hidden-hash", RolUsuario.ADMIN);
        account.setId(7L);
        when(autenticacionService.autenticar("admin@example.com", "test-only-password", "127.0.0.1"))
                .thenReturn(account);
        when(usuarioAppDetailsService.loadUserByUsername("admin@example.com"))
                .thenReturn(new UsuarioAppUserDetails(account));

        var csrfResult = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        var session = csrfResult.getRequest().getSession(false);
        String csrfToken = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
                .get("token").asText();

        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .session((org.springframework.mock.web.MockHttpSession) session)
                        .header("X-CSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.com","password":"test-only-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        var authenticatedSession = (org.springframework.mock.web.MockHttpSession)
                loginResult.getRequest().getSession(false);
        org.assertj.core.api.Assertions.assertThat(authenticatedSession.getAttribute(
                org.springframework.security.web.context.HttpSessionSecurityContextRepository
                        .SPRING_SECURITY_CONTEXT_KEY)).isNotNull();

        mockMvc.perform(get("/api/v1/auth/me").session(
                        (org.springframework.mock.web.MockHttpSession) authenticatedSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .session((org.springframework.mock.web.MockHttpSession) authenticatedSession)
                        .with(csrf()))
                .andExpect(status().isNoContent());
        org.assertj.core.api.Assertions.assertThat(authenticatedSession.isInvalid()).isTrue();
    }

    @Test
    void adminEndpointsAreAdminOnlyAndCreationReturnsOneTimePassword() throws Exception {
        UsuarioResumenResponse summary = new UsuarioResumenResponse(
                9L, "new@example.com", "New User", RolUsuario.OPERADOR, true, true, Instant.now());
        when(usuarioCuentaService.listarUsuarios()).thenReturn(List.of(summary));
        when(usuarioCuentaService.crearUsuario(any(), eq("admin@example.com"), eq("ADMIN")))
                .thenReturn(new UsuarioCreadoResponse(summary, "one-time-password"));

        mockMvc.perform(get("/api/v1/admin/users").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("new@example.com"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());

        for (String role : List.of("SUPERVISOR", "OPERADOR", "AUDITOR")) {
            mockMvc.perform(get("/api/v1/admin/users").with(user("user").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/admin/users")
                            .with(user("user").roles(role))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"new@example.com\",\"nombre\":\"New\",\"rol\":\"OPERADOR\"}"))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(post("/api/v1/admin/users")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"nombre\":\"New\",\"rol\":\"OPERADOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordTemporal").value("one-time-password"))
                .andExpect(jsonPath("$.usuario.passwordHash").doesNotExist());
        verify(usuarioCuentaService).crearUsuario(
                any(), eq("admin@example.com"), eq("ADMIN"));
    }

    @Test
    void roleMatrixSeparatesReadsFromMutationsAndForcedPasswordChange() throws Exception {
        for (String role : List.of("ADMIN", "SUPERVISOR", "OPERADOR", "AUDITOR")) {
            mockMvc.perform(get("/api/v1/incidentes").with(user("user").roles(role)))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/entidades").with(user("user").roles(role)))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/reportes").with(user("user").roles(role)))
                    .andExpect(status().isOk());
        }
        for (String role : List.of("ADMIN", "SUPERVISOR")) {
            mockMvc.perform(post("/api/v1/entidades").with(user("user").roles(role)).with(csrf()))
                    .andExpect(status().isOk());
        }
        for (String role : List.of("OPERADOR", "AUDITOR")) {
            mockMvc.perform(post("/api/v1/entidades").with(user("user").roles(role)).with(csrf()))
                    .andExpect(status().isForbidden());
        }
        for (String role : List.of("ADMIN", "SUPERVISOR", "OPERADOR")) {
            mockMvc.perform(post("/api/v1/incidentes").with(user("user").roles(role)).with(csrf()))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/v1/incidentes").with(user("user").roles("AUDITOR")).with(csrf()))
                .andExpect(status().isForbidden());
        for (String role : List.of("ADMIN", "SUPERVISOR", "OPERADOR", "AUDITOR")) {
            mockMvc.perform(post("/api/v1/reportes/generar-sft").with(user("user").roles(role)).with(csrf()))
                    .andExpect(status().isOk());
        }

        UsuarioApp forced = new UsuarioApp("temp@example.com", "Temp", "hash", RolUsuario.OPERADOR);
        forced.setId(9L);
        forced.setDebeCambiarPassword(true);
        UsuarioApp actualizada = new UsuarioApp("temp@example.com", "Temp", "new-hash", RolUsuario.OPERADOR);
        actualizada.setId(9L);
        when(autenticacionService.cambiarPassword(9L, "temporary", "new-password-strong"))
                .thenReturn(actualizada);
        mockMvc.perform(get("/api/v1/auth/me").with(user(new UsuarioAppUserDetails(forced))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.debeCambiarPassword").value(true));
        mockMvc.perform(post("/api/v1/auth/password")
                        .with(user(new UsuarioAppUserDetails(forced)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"temporary\",\"newPassword\":\"new-password-strong\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/incidentes").with(user(new UsuarioAppUserDetails(forced))))
                .andExpect(status().isForbidden());
    }

    @Test
    void sessionRetainsForcedPasswordChangeAfterFailureAndRefreshesAfterSuccess() throws Exception {
        UsuarioApp usuario = new UsuarioApp("pending@example.test", "Pending", "temporary-hash", RolUsuario.OPERADOR);
        usuario.setId(13L);
        usuario.setDebeCambiarPassword(true);
        UsuarioApp actualizada = new UsuarioApp("pending@example.test", "Pending", "changed-hash", RolUsuario.OPERADOR);
        actualizada.setId(13L);

        var details = new UsuarioAppUserDetails(usuario);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(details, null, details.getAuthorities());
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));

        when(autenticacionService.cambiarPassword(13L, "temporary", "new-password-strong"))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("audit unavailable"))
                .thenReturn(actualizada);
        String payload = """
                {"currentPassword":"temporary","newPassword":"new-password-strong"}
                """;
        mockMvc.perform(post("/api/v1/auth/password").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isInternalServerError());
        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(jsonPath("$.debeCambiarPassword").value(true));
        mockMvc.perform(get("/api/v1/incidentes").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auth/password").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.debeCambiarPassword").value(false));
        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(jsonPath("$.debeCambiarPassword").value(false));
        mockMvc.perform(get("/api/v1/incidentes").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void auditReadIsRestrictedToAdministratorsAndAuditors() throws Exception {
        for (String role : List.of("ADMIN", "AUDITOR")) {
            mockMvc.perform(get("/api/v1/auditoria").with(user("user").roles(role)))
                    .andExpect(status().isOk());
        }
        for (String role : List.of("SUPERVISOR", "OPERADOR")) {
            mockMvc.perform(get("/api/v1/auditoria").with(user("user").roles(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @org.springframework.web.bind.annotation.RestController
    static class MatrixEndpoint {
        @org.springframework.web.bind.annotation.GetMapping({
                "/api/v1/incidentes", "/api/v1/entidades", "/api/v1/reportes", "/api/v1/auditoria"})
        Object read() {
            return java.util.Map.of("ok", true);
        }

        @org.springframework.web.bind.annotation.PostMapping({
                "/api/v1/entidades", "/api/v1/incidentes", "/api/v1/reportes/generar-sft"})
        Object write() {
            return java.util.Map.of("ok", true);
        }
    }
}
