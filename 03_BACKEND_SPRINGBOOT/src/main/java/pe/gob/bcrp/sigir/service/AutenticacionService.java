package pe.gob.bcrp.sigir.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;

import java.util.Map;

@Service
public class AutenticacionService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioAppRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService auditEventService;

    public AutenticacionService(
            AuthenticationManager authenticationManager,
            UsuarioAppRepository repository,
            PasswordEncoder passwordEncoder,
            AuditEventService auditEventService) {
        this.authenticationManager = authenticationManager;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.auditEventService = auditEventService;
    }

    public UsuarioApp autenticar(String email, String password, String sourceIp) throws AuthenticationException {
        String normalizedEmail = UsuarioApp.normalizarEmail(email);
        AuditActor actor = new AuditActor(actorIdentifier(normalizedEmail), null);
        try {
            if (normalizedEmail == null || normalizedEmail.isBlank() || password == null) {
                throw new org.springframework.security.authentication.BadCredentialsException(
                        "Invalid email or password");
            }
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(normalizedEmail, password));
            UsuarioApp usuario = repository.findByEmail(normalizedEmail)
                    .filter(UsuarioApp::isActivo)
                    .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException(
                            "Invalid email or password"));
            auditEventService.registrar(
                    AuditEventType.LOGIN_SUCCESS,
                    AuditEventOutcome.SUCCESS,
                    new AuditActor(usuario.getEmail(), usuario.getRol().name()),
                    "USER",
                    usuario.getId() == null ? null : usuario.getId().toString(),
                    sourceIp,
                    Map.of());
            return usuario;
        } catch (AuthenticationException ex) {
            auditEventService.registrar(
                    AuditEventType.LOGIN_FAILURE,
                    AuditEventOutcome.FAILURE,
                    actor,
                    "USER",
                    null,
                    sourceIp,
                    Map.of());
            throw ex;
        }
    }

    @Transactional
    public UsuarioApp cambiarPassword(Long usuarioId, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 12) {
            throw new IllegalArgumentException("The new password must contain at least 12 characters.");
        }
        UsuarioApp persisted = repository.findById(usuarioId)
                .filter(UsuarioApp::isActivo)
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException(
                        "Invalid current password"));
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, persisted.getPasswordHash())) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Invalid current password");
        }

        String newHash = passwordEncoder.encode(newPassword);
        persisted.setPasswordHash(newHash);
        persisted.setDebeCambiarPassword(false);
        repository.save(persisted);

        auditEventService.registrar(
                AuditEventType.PASSWORD_CHANGED,
                AuditEventOutcome.SUCCESS,
                new AuditActor(persisted.getEmail(), persisted.getRol().name()),
                "USER",
                persisted.getId().toString(),
                null,
                Map.of());
        return persisted;
    }

    private String actorIdentifier(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            return "UNKNOWN_LOGIN";
        }
        return normalizedEmail.length() <= 254 ? normalizedEmail : normalizedEmail.substring(0, 254);
    }
}
