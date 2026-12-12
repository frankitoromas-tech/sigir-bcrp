package pe.gob.bcrp.sigir.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.SolicitudUsuario;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.SolicitudUsuarioRepository;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.dto.usuarios.RegistrarSolicitudUsuarioRequest;
import pe.gob.bcrp.sigir.web.dto.usuarios.SolicitudUsuarioPendienteResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioResumenResponse;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@Service
public class SolicitudUsuarioService {

    private static final String RECURSO_SOLICITUD = "USER_REGISTRATION_REQUEST";
    private static final String VIOLACION_UNICIDAD = "23505";

    private final SolicitudUsuarioRepository solicitudes;
    private final UsuarioAppRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService auditoria;

    public SolicitudUsuarioService(
            SolicitudUsuarioRepository solicitudes, UsuarioAppRepository usuarios,
            PasswordEncoder passwordEncoder, AuditEventService auditoria) {
        this.solicitudes = solicitudes;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.auditoria = auditoria;
    }

    @Transactional
    public void solicitar(RegistrarSolicitudUsuarioRequest request, String sourceIp) {
        String email = request.email();
        // La codificación también se realiza cuando el correo está ocupado.
        String passwordHash = passwordEncoder.encode(request.password());
        if (usuarios.existsByEmail(email) || solicitudes.existsByEmail(email)) {
            auditarDuplicado(email, sourceIp);
            return;
        }
        SolicitudUsuario solicitud;
        try {
            solicitud = solicitudes.saveAndFlush(new SolicitudUsuario(email, request.nombre(), passwordHash));
        } catch (DataIntegrityViolationException ex) {
            if (esViolacionDeUnicidad(ex)) {
                throw new SolicitudDuplicadaConcurrenteException();
            }
            throw ex;
        }
        auditoria.registrar(AuditEventType.USER_REGISTRATION_REQUESTED, AuditEventOutcome.SUCCESS,
                new AuditActor(email, null), RECURSO_SOLICITUD, solicitud.getId().toString(), sourceIp, Map.of());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarDuplicadoTrasConflicto(String email, String sourceIp) {
        auditarDuplicado(email, sourceIp);
    }

    @Transactional(readOnly = true)
    public List<SolicitudUsuarioPendienteResponse> listarPendientes() {
        return solicitudes.findAllByOrderBySolicitadoEnAscIdAsc().stream()
                .map(SolicitudUsuarioPendienteResponse::desde)
                .toList();
    }

    @Transactional
    public UsuarioResumenResponse aprobar(Long id, RolUsuario rol, String actorEmail, String actorRole) {
        SolicitudUsuario solicitud = bloquearSolicitud(id);
        if (usuarios.existsByEmail(solicitud.getEmail())) {
            throw new UsuarioCuentaService.CorreoDuplicadoException();
        }

        UsuarioApp usuario = new UsuarioApp(solicitud.getEmail(), solicitud.getNombre(), solicitud.getPasswordHash(), rol);
        usuario.setCreadoPor(actorEmail);
        try {
            usuario = usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            if (esViolacionDeUnicidad(ex)) {
                throw new UsuarioCuentaService.CorreoDuplicadoException();
            }
            throw ex;
        }
        solicitudes.delete(solicitud);
        auditoria.registrar(AuditEventType.USER_REGISTRATION_APPROVED, AuditEventOutcome.SUCCESS,
                new AuditActor(actorEmail, actorRole), RECURSO_SOLICITUD, id.toString(), null,
                Map.of("email", usuario.getEmail(), "role", rol.name()));
        return UsuarioResumenResponse.desde(usuario);
    }

    @Transactional
    public void rechazar(Long id, String actorEmail, String actorRole) {
        SolicitudUsuario solicitud = bloquearSolicitud(id);
        solicitudes.delete(solicitud);
        auditoria.registrar(AuditEventType.USER_REGISTRATION_REJECTED, AuditEventOutcome.SUCCESS,
                new AuditActor(actorEmail, actorRole), RECURSO_SOLICITUD, id.toString(), null,
                Map.of("email", solicitud.getEmail()));
    }

    private SolicitudUsuario bloquearSolicitud(Long id) {
        return solicitudes.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud de cuenta ya no está pendiente."));
    }

    private void auditarDuplicado(String email, String sourceIp) {
        auditoria.registrar(AuditEventType.USER_REGISTRATION_REQUESTED, AuditEventOutcome.FAILURE,
                new AuditActor(email, null), RECURSO_SOLICITUD, null, sourceIp, Map.of());
    }

    private boolean esViolacionDeUnicidad(DataIntegrityViolationException exception) {
        return exception.getMostSpecificCause() instanceof SQLException sql
                && VIOLACION_UNICIDAD.equals(sql.getSQLState());
    }

    public static class SolicitudDuplicadaConcurrenteException extends RuntimeException {
    }
}
