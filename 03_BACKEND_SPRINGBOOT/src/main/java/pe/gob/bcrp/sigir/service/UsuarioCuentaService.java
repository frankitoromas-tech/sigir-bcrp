package pe.gob.bcrp.sigir.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.dto.usuarios.CrearUsuarioRequest;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioCreadoResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioResumenResponse;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UsuarioCuentaService {

    private static final String PASSWORD_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%_-";
    private static final int PASSWORD_LENGTH = 24;

    private final UsuarioAppRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;
    private final AuditEventService auditEventService;

    @Autowired
    public UsuarioCuentaService(
            UsuarioAppRepository repository,
            PasswordEncoder passwordEncoder,
            AuditEventService auditEventService) {
        this(repository, passwordEncoder, new SecureRandom(), auditEventService);
    }

    UsuarioCuentaService(
            UsuarioAppRepository repository,
            PasswordEncoder passwordEncoder,
            SecureRandom secureRandom,
            AuditEventService auditEventService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.secureRandom = secureRandom;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumenResponse> listarUsuarios() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(UsuarioResumenResponse::desde)
                .collect(Collectors.toList());
    }

    @Transactional
    public UsuarioCreadoResponse crearUsuario(CrearUsuarioRequest request, String actorEmail, String actorRole) {
        String email = UsuarioApp.normalizarEmail(request.email());
        if (repository.existsByEmail(email)) {
            throw new CorreoDuplicadoException();
        }
        String temporal = generarPasswordTemporal();
        UsuarioApp usuario = new UsuarioApp(
                email, request.nombre().trim(), passwordEncoder.encode(temporal), request.rol());
        usuario.setDebeCambiarPassword(true);
        usuario.setActivo(true);
        usuario.setCreadoPor(actorEmail);
        UsuarioApp guardado;
        try {
            guardado = repository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new CorreoDuplicadoException();
        }
        auditEventService.registrar(
                AuditEventType.USER_CREATED,
                AuditEventOutcome.SUCCESS,
                new AuditActor(actorEmail, actorRole),
                "USER",
                guardado.getId() == null ? null : guardado.getId().toString(),
                null,
                Map.of("email", guardado.getEmail(), "role", guardado.getRol().name()));
        return new UsuarioCreadoResponse(UsuarioResumenResponse.desde(guardado), temporal);
    }

    private String generarPasswordTemporal() {
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            password.append(PASSWORD_ALPHABET.charAt(secureRandom.nextInt(PASSWORD_ALPHABET.length())));
        }
        return password.toString();
    }

    public static class CorreoDuplicadoException extends RuntimeException {
    }
}
