package pe.gob.bcrp.sigir.web.dto;

import pe.gob.bcrp.sigir.domain.entity.HistorialEstado;

import java.time.LocalDateTime;

public record HistorialEstadoResponseDTO(
        Long idHistorial,
        String estadoAnterior,
        String estadoNuevo,
        LocalDateTime fechaTransicion,
        String usuarioResponsable,
        String comentarioTecnico) {

    public static HistorialEstadoResponseDTO desde(HistorialEstado historial) {
        return new HistorialEstadoResponseDTO(
                historial.getIdHistorial(),
                historial.getEstadoAnterior(),
                historial.getEstadoNuevo(),
                historial.getFechaTransicion(),
                historial.getUsuarioResponsable(),
                historial.getComentarioTecnico());
    }
}
