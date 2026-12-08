package pe.gob.bcrp.sigir.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;

import java.time.LocalDateTime;

/**
 * DTO de entrada para solicitar la transición de estado de un incidente en su ciclo de vida normativo.
 *
 * <p>Se recibe como cuerpo JSON en {@code PATCH /api/v1/incidentes/{id}/estado}. La validación Bean Validation
 * se aplica con {@code @Valid} en el controlador; si falla, se responde HTTP 400 en formato RFC 7807.</p>
 */
public class CambioEstadoDTO {

    /**
     * Estado destino de la transición.
     *
     * Regla: obligatorio ({@code @NotNull}).
     */
    @NotNull(message = "El nuevo estado es obligatorio")
    private EstadoIncidente nuevoEstado;

    /**
     * Comentario técnico que justifica la transición.
     *
     * Regla: obligatorio y no vacío ({@code @NotBlank}).
     */
    @NotBlank(message = "El comentario técnico que justifica la transición es obligatorio")
    private String comentarioTecnico;

    /**
     * Fecha y hora de solución del incidente.
     *
     * Opcional; según el comentario original del código, se requiere al pasar a RESUELTO o CERRADO.
     */
    private LocalDateTime fechaHoraSolucion; // Opcional, requerido al pasar a RESUELTO/CERRADO

    /**
     * Construye un {@code CambioEstadoDTO} vacío (requerido por Jackson y el binding de Spring).
     */
    public CambioEstadoDTO() {
    }

    /**
     * Construye un {@code CambioEstadoDTO} con todos sus campos.
     *
     * @param nuevoEstado el nuevo estado destino del incidente
     * @param comentarioTecnico el comentario técnico que justifica la transición
     * @param fechaHoraSolucion la fecha y hora de solución del incidente (opcional)
     */
    public CambioEstadoDTO(EstadoIncidente nuevoEstado, String comentarioTecnico, LocalDateTime fechaHoraSolucion) {
        this.nuevoEstado = nuevoEstado;
        this.comentarioTecnico = comentarioTecnico;
        this.fechaHoraSolucion = fechaHoraSolucion;
    }

    /**
     * Crea un nuevo constructor fluido (builder) de este DTO.
     *
     * @return un {@link CambioEstadoDTOBuilder} nuevo
     */
    public static CambioEstadoDTOBuilder builder() {
        return new CambioEstadoDTOBuilder();
    }

    /**
     * Obtiene el nuevo estado destino del incidente.
     *
     * @return el nuevo estado destino del incidente
     */
    public EstadoIncidente getNuevoEstado() {
        return nuevoEstado;
    }

    /**
     * Establece el nuevo estado destino del incidente.
     *
     * @param nuevoEstado el nuevo estado destino del incidente
     */
    public void setNuevoEstado(EstadoIncidente nuevoEstado) {
        this.nuevoEstado = nuevoEstado;
    }

    /**
     * Obtiene el comentario técnico que justifica la transición.
     *
     * @return el comentario técnico que justifica la transición
     */
    public String getComentarioTecnico() {
        return comentarioTecnico;
    }

    /**
     * Establece el comentario técnico que justifica la transición.
     *
     * @param comentarioTecnico el comentario técnico que justifica la transición
     */
    public void setComentarioTecnico(String comentarioTecnico) {
        this.comentarioTecnico = comentarioTecnico;
    }

    /**
     * Obtiene la fecha y hora de solución del incidente (opcional).
     *
     * @return la fecha y hora de solución del incidente (opcional)
     */
    public LocalDateTime getFechaHoraSolucion() {
        return fechaHoraSolucion;
    }

    /**
     * Establece la fecha y hora de solución del incidente (opcional).
     *
     * @param fechaHoraSolucion la fecha y hora de solución del incidente (opcional)
     */
    public void setFechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
        this.fechaHoraSolucion = fechaHoraSolucion;
    }

    /**
     * Builder fluido para {@link CambioEstadoDTO}.
     */
    public static class CambioEstadoDTOBuilder {
        private EstadoIncidente nuevoEstado;
        private String comentarioTecnico;
        private LocalDateTime fechaHoraSolucion;

        CambioEstadoDTOBuilder() {
        }

        /**
         * Establece el nuevo estado destino del incidente.
         *
         * @param nuevoEstado el nuevo estado destino del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public CambioEstadoDTOBuilder nuevoEstado(EstadoIncidente nuevoEstado) {
            this.nuevoEstado = nuevoEstado;
            return this;
        }

        /**
         * Establece el comentario técnico que justifica la transición.
         *
         * @param comentarioTecnico el comentario técnico que justifica la transición
         * @return este mismo builder, para encadenar llamadas
         */
        public CambioEstadoDTOBuilder comentarioTecnico(String comentarioTecnico) {
            this.comentarioTecnico = comentarioTecnico;
            return this;
        }

        /**
         * Establece la fecha y hora de solución del incidente (opcional).
         *
         * @param fechaHoraSolucion la fecha y hora de solución del incidente (opcional)
         * @return este mismo builder, para encadenar llamadas
         */
        public CambioEstadoDTOBuilder fechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
            this.fechaHoraSolucion = fechaHoraSolucion;
            return this;
        }

        /**
         * Construye la instancia con los valores acumulados en el builder.
         *
         * @return un nuevo {@link CambioEstadoDTO}
         */
        public CambioEstadoDTO build() {
            return new CambioEstadoDTO(nuevoEstado, comentarioTecnico, fechaHoraSolucion);
        }
    }
}
