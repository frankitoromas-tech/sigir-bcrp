package pe.gob.bcrp.sigir.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.bcrp.sigir.service.SolicitudUsuarioService;
import pe.gob.bcrp.sigir.web.dto.usuarios.RegistrarSolicitudUsuarioRequest;
import pe.gob.bcrp.sigir.web.dto.usuarios.SolicitudUsuarioRecibidaResponse;

@RestController
@RequestMapping("/api/v1/auth/registration-requests")
public class RegistroPublicoController {

    private static final SolicitudUsuarioRecibidaResponse RESPUESTA = new SolicitudUsuarioRecibidaResponse(
            "Si corresponde registrar la solicitud, un administrador deberá aprobarla antes de habilitar el acceso.");

    private final SolicitudUsuarioService solicitudes;

    public RegistroPublicoController(SolicitudUsuarioService solicitudes) {
        this.solicitudes = solicitudes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SolicitudUsuarioRecibidaResponse registrar(
            @Valid @RequestBody RegistrarSolicitudUsuarioRequest solicitud, HttpServletRequest request) {
        String sourceIp = request.getRemoteAddr();
        try {
            solicitudes.solicitar(solicitud, sourceIp);
        } catch (SolicitudUsuarioService.SolicitudDuplicadaConcurrenteException ex) {
            solicitudes.registrarDuplicadoTrasConflicto(solicitud.email(), sourceIp);
        }
        return RESPUESTA;
    }
}
