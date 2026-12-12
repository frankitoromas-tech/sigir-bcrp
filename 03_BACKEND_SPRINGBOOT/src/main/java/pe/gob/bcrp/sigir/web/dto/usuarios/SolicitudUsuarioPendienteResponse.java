package pe.gob.bcrp.sigir.web.dto.usuarios;

import pe.gob.bcrp.sigir.domain.entity.SolicitudUsuario;

import java.time.Instant;

public record SolicitudUsuarioPendienteResponse(Long id, String email, String nombre, Instant solicitadoEn) {

    public static SolicitudUsuarioPendienteResponse desde(SolicitudUsuario solicitud) {
        return new SolicitudUsuarioPendienteResponse(
                solicitud.getId(), solicitud.getEmail(), solicitud.getNombre(), solicitud.getSolicitadoEn());
    }
}
