package pe.gob.bcrp.sigir.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.security.UsuarioAppDetailsService;
import pe.gob.bcrp.sigir.security.UsuarioAppUserDetails;
import pe.gob.bcrp.sigir.service.AutenticacionService;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventPersistenceException;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.dto.auth.CambioPasswordRequest;
import pe.gob.bcrp.sigir.web.dto.auth.CsrfTokenResponse;
import pe.gob.bcrp.sigir.web.dto.auth.LoginRequest;
import pe.gob.bcrp.sigir.web.dto.auth.UsuarioSesionResponse;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AutenticacionController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AutenticacionController.class);
    private static final String GENERIC_LOGIN_ERROR = "Invalid email or password";

    private final AutenticacionService autenticacionService;
    private final UsuarioAppDetailsService userDetailsService;
    private final AuditEventService auditEventService;
    private final HttpSessionSecurityContextRepository securityContextRepository;

    public AutenticacionController(
            AutenticacionService autenticacionService,
            UsuarioAppDetailsService userDetailsService,
            AuditEventService auditEventService) {
        this.autenticacionService = autenticacionService;
        this.userDetailsService = userDetailsService;
        this.auditEventService = auditEventService;
        this.securityContextRepository = new HttpSessionSecurityContextRepository();
    }

    @GetMapping("/csrf")
    public CsrfTokenResponse csrf(CsrfToken csrfToken) {
        return new CsrfTokenResponse(csrfToken.getToken(), csrfToken.getHeaderName());
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request, HttpServletRequest servletRequest, HttpServletResponse response) {
        try {
            UsuarioApp usuario = autenticacionService.autenticar(
                    request == null ? null : request.email(),
                    request == null ? null : request.password(),
                    servletRequest.getRemoteAddr());
            UserDetails details = userDetailsService.loadUserByUsername(usuario.getEmail());

            if (servletRequest.getSession(false) != null) {
                servletRequest.changeSessionId();
            }
            guardarSesion(details, servletRequest, response);

            return ResponseEntity.ok(UsuarioSesionResponse.desde(usuario));
        } catch (AuthenticationException ex) {
            SecurityContextHolder.clearContext();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", GENERIC_LOGIN_ERROR));
        } catch (DataAccessException | AuditEventPersistenceException ex) {
            SecurityContextHolder.clearContext();
            LOGGER.error("Unable to persist authentication audit event", ex);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/me")
    public UsuarioSesionResponse me(Authentication authentication) {
        UsuarioAppUserDetails details = (UsuarioAppUserDetails) authentication.getPrincipal();
        return UsuarioSesionResponse.desde(details.getUsuario());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        AuditActor actor = auditActor(authentication);
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        try {
            auditEventService.registrar(
                    AuditEventType.LOGOUT,
                    AuditEventOutcome.SUCCESS,
                    actor,
                    "USER",
                    null,
                    request.getRemoteAddr(),
                    Map.of());
            return ResponseEntity.noContent().build();
        } catch (DataAccessException | AuditEventPersistenceException ex) {
            LOGGER.error("Unable to persist logout audit event", ex);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/password")
    public ResponseEntity<?> cambiarPassword(
            @Valid @RequestBody CambioPasswordRequest request, Authentication authentication,
            HttpServletRequest servletRequest, HttpServletResponse response) {
        UsuarioAppUserDetails details = (UsuarioAppUserDetails) authentication.getPrincipal();
        UsuarioApp usuario = details.getUsuario();
        try {
            UsuarioApp actualizado = autenticacionService.cambiarPassword(
                    usuario.getId(), request.currentPassword(), request.newPassword());
            guardarSesion(new UsuarioAppUserDetails(actualizado), servletRequest, response);
            return ResponseEntity.ok(UsuarioSesionResponse.desde(actualizado));
        } catch (org.springframework.security.authentication.BadCredentialsException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", "Password could not be changed."));
        }
    }

    private void guardarSesion(UserDetails details, HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                details, null, details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    private AuditActor auditActor(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return new AuditActor("UNKNOWN_LOGOUT", null);
        }
        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElse(null);
        return new AuditActor(authentication.getName(), role);
    }
}
