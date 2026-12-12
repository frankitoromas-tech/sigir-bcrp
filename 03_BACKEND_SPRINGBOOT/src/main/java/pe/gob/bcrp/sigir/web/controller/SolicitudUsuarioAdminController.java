package pe.gob.bcrp.sigir.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.service.SolicitudUsuarioService;
import pe.gob.bcrp.sigir.service.UsuarioCuentaService;
import pe.gob.bcrp.sigir.web.dto.usuarios.AprobarSolicitudUsuarioRequest;
import pe.gob.bcrp.sigir.web.dto.usuarios.SolicitudUsuarioPendienteResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioResumenResponse;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users/registration-requests")
public class SolicitudUsuarioAdminController {

    private final SolicitudUsuarioService solicitudes;

    public SolicitudUsuarioAdminController(SolicitudUsuarioService solicitudes) {
        this.solicitudes = solicitudes;
    }

    @GetMapping
    public List<SolicitudUsuarioPendienteResponse> listar() {
        return solicitudes.listarPendientes();
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResumenResponse aprobar(@PathVariable Long id,
                                         @Valid @RequestBody AprobarSolicitudUsuarioRequest request,
                                         @AuthenticationPrincipal UserDetails actor) {
        return solicitudes.aprobar(id, request.rol(), actor.getUsername(), RolUsuario.ADMIN.name());
    }

    @PostMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable Long id, @AuthenticationPrincipal UserDetails actor) {
        solicitudes.rechazar(id, actor.getUsername(), RolUsuario.ADMIN.name());
    }

    @ExceptionHandler(UsuarioCuentaService.CorreoDuplicadoException.class)
    public ProblemDetail correoDuplicado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "El correo ya tiene una cuenta. Puedes rechazar la solicitud pendiente.");
    }
}
