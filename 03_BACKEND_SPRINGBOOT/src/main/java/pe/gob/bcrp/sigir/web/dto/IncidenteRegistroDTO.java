package pe.gob.bcrp.sigir.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pe.gob.bcrp.sigir.domain.enums.Severidad;

import java.time.LocalDateTime;

/**
 * DTO de entrada para el registro manual de un incidente.
 *
 * <p>Se recibe como cuerpo JSON en {@code POST /api/v1/incidentes} y {@code POST /api/v1/incidentes/manual}.
 * Los campos obligatorios se validan con Bean Validation; ante un incumplimiento se responde HTTP 400
 * (RFC 7807) con el detalle en {@code invalidParams}.</p>
 */
public class IncidenteRegistroDTO {

    /**
     * Identificador de la entidad afectada.
     *
     * Regla: obligatorio ({@code @NotNull}).
     */
    @NotNull(message = "El identificador de la entidad es obligatorio")
    private Long idEntidad;

    /**
     * Código normativo de la categoría; el código original lo ejemplifica con {@code DISP_SERV}, {@code FRAUDE_FIN} y {@code BRECHA_DATOS}.
     *
     * Regla: obligatorio y no vacío ({@code @NotBlank}).
     */
    @NotBlank(message = "El código normativo de la categoría es obligatorio")
    private String codigoCategoria; // 'DISP_SERV', 'FRAUDE_FIN', 'BRECHA_DATOS'

    /**
     * Severidad del incidente.
     *
     * Regla: obligatorio ({@code @NotNull}).
     */
    @NotNull(message = "La severidad es obligatoria")
    private Severidad severidad;

    /**
     * Fecha y hora de inicio del incidente.
     *
     * Regla: obligatorio ({@code @NotNull}).
     */
    @NotNull(message = "La fecha y hora de inicio del incidente es obligatoria")
    private LocalDateTime fechaHoraInicio;

    /**
     * Servicio o componente afectado.
     *
     * Regla: obligatorio y no vacío ({@code @NotBlank}).
     */
    @NotBlank(message = "El servicio o componente afectado es obligatorio")
    private String servicioAfectado;

    /**
     * Descripción técnica del incidente.
     *
     * Regla: obligatorio y no vacío ({@code @NotBlank}).
     */
    @NotBlank(message = "La descripción técnica del incidente es obligatoria")
    private String descripcionDetallada;

    /**
     * Cantidad estimada de usuarios impactados.
     *
     * Opcional; valor por defecto 0. El constructor completo sustituye {@code null} por 0.
     */
    private Integer impactoEstimadoUsuarios = 0;

    /**
     * Construye un {@code IncidenteRegistroDTO} vacío (requerido por Jackson y el binding de Spring).
     */
    public IncidenteRegistroDTO() {
    }

    /**
     * Construye un {@code IncidenteRegistroDTO} con todos sus campos.
     *
     * @param idEntidad el identificador de la entidad afectada
     * @param codigoCategoria el código normativo de la categoría del incidente
     * @param severidad la severidad del incidente
     * @param fechaHoraInicio la fecha y hora de inicio del incidente
     * @param servicioAfectado el servicio o componente afectado
     * @param descripcionDetallada la descripción técnica detallada del incidente
     * @param impactoEstimadoUsuarios la cantidad estimada de usuarios impactados
     */
    public IncidenteRegistroDTO(Long idEntidad, String codigoCategoria, Severidad severidad,
                                LocalDateTime fechaHoraInicio, String servicioAfectado,
                                String descripcionDetallada, Integer impactoEstimadoUsuarios) {
        this.idEntidad = idEntidad;
        this.codigoCategoria = codigoCategoria;
        this.severidad = severidad;
        this.fechaHoraInicio = fechaHoraInicio;
        this.servicioAfectado = servicioAfectado;
        this.descripcionDetallada = descripcionDetallada;
        this.impactoEstimadoUsuarios = impactoEstimadoUsuarios != null ? impactoEstimadoUsuarios : 0;
    }

    /**
     * Crea un nuevo constructor fluido (builder) de este DTO.
     *
     * @return un {@link IncidenteRegistroDTOBuilder} nuevo (con {@code impactoEstimadoUsuarios} en 0)
     */
    public static IncidenteRegistroDTOBuilder builder() {
        return new IncidenteRegistroDTOBuilder();
    }

    /**
     * Obtiene el identificador de la entidad afectada.
     *
     * @return el identificador de la entidad afectada
     */
    public Long getIdEntidad() {
        return idEntidad;
    }

    /**
     * Establece el identificador de la entidad afectada.
     *
     * @param idEntidad el identificador de la entidad afectada
     */
    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }

    /**
     * Obtiene el código normativo de la categoría del incidente.
     *
     * @return el código normativo de la categoría del incidente
     */
    public String getCodigoCategoria() {
        return codigoCategoria;
    }

    /**
     * Establece el código normativo de la categoría del incidente.
     *
     * @param codigoCategoria el código normativo de la categoría del incidente
     */
    public void setCodigoCategoria(String codigoCategoria) {
        this.codigoCategoria = codigoCategoria;
    }

    /**
     * Obtiene la severidad del incidente.
     *
     * @return la severidad del incidente
     */
    public Severidad getSeveridad() {
        return severidad;
    }

    /**
     * Establece la severidad del incidente.
     *
     * @param severidad la severidad del incidente
     */
    public void setSeveridad(Severidad severidad) {
        this.severidad = severidad;
    }

    /**
     * Obtiene la fecha y hora de inicio del incidente.
     *
     * @return la fecha y hora de inicio del incidente
     */
    public LocalDateTime getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    /**
     * Establece la fecha y hora de inicio del incidente.
     *
     * @param fechaHoraInicio la fecha y hora de inicio del incidente
     */
    public void setFechaHoraInicio(LocalDateTime fechaHoraInicio) {
        this.fechaHoraInicio = fechaHoraInicio;
    }

    /**
     * Obtiene el servicio o componente afectado.
     *
     * @return el servicio o componente afectado
     */
    public String getServicioAfectado() {
        return servicioAfectado;
    }

    /**
     * Establece el servicio o componente afectado.
     *
     * @param servicioAfectado el servicio o componente afectado
     */
    public void setServicioAfectado(String servicioAfectado) {
        this.servicioAfectado = servicioAfectado;
    }

    /**
     * Obtiene la descripción técnica detallada del incidente.
     *
     * @return la descripción técnica detallada del incidente
     */
    public String getDescripcionDetallada() {
        return descripcionDetallada;
    }

    /**
     * Establece la descripción técnica detallada del incidente.
     *
     * @param descripcionDetallada la descripción técnica detallada del incidente
     */
    public void setDescripcionDetallada(String descripcionDetallada) {
        this.descripcionDetallada = descripcionDetallada;
    }

    /**
     * Obtiene la cantidad estimada de usuarios impactados.
     *
     * @return la cantidad estimada de usuarios impactados
     */
    public Integer getImpactoEstimadoUsuarios() {
        return impactoEstimadoUsuarios;
    }

    /**
     * Establece la cantidad estimada de usuarios impactados.
     *
     * @param impactoEstimadoUsuarios la cantidad estimada de usuarios impactados
     */
    public void setImpactoEstimadoUsuarios(Integer impactoEstimadoUsuarios) {
        this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
    }

    /**
     * Builder fluido para {@link IncidenteRegistroDTO}; {@code impactoEstimadoUsuarios} inicia en 0.
     */
    public static class IncidenteRegistroDTOBuilder {
        private Long idEntidad;
        private String codigoCategoria;
        private Severidad severidad;
        private LocalDateTime fechaHoraInicio;
        private String servicioAfectado;
        private String descripcionDetallada;
        private Integer impactoEstimadoUsuarios = 0;

        IncidenteRegistroDTOBuilder() {
        }

        /**
         * Establece el identificador de la entidad afectada.
         *
         * @param idEntidad el identificador de la entidad afectada
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder idEntidad(Long idEntidad) {
            this.idEntidad = idEntidad;
            return this;
        }

        /**
         * Establece el código normativo de la categoría del incidente.
         *
         * @param codigoCategoria el código normativo de la categoría del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder codigoCategoria(String codigoCategoria) {
            this.codigoCategoria = codigoCategoria;
            return this;
        }

        /**
         * Establece la severidad del incidente.
         *
         * @param severidad la severidad del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder severidad(Severidad severidad) {
            this.severidad = severidad;
            return this;
        }

        /**
         * Establece la fecha y hora de inicio del incidente.
         *
         * @param fechaHoraInicio la fecha y hora de inicio del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder fechaHoraInicio(LocalDateTime fechaHoraInicio) {
            this.fechaHoraInicio = fechaHoraInicio;
            return this;
        }

        /**
         * Establece el servicio o componente afectado.
         *
         * @param servicioAfectado el servicio o componente afectado
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder servicioAfectado(String servicioAfectado) {
            this.servicioAfectado = servicioAfectado;
            return this;
        }

        /**
         * Establece la descripción técnica detallada del incidente.
         *
         * @param descripcionDetallada la descripción técnica detallada del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder descripcionDetallada(String descripcionDetallada) {
            this.descripcionDetallada = descripcionDetallada;
            return this;
        }

        /**
         * Establece la cantidad estimada de usuarios impactados.
         *
         * @param impactoEstimadoUsuarios la cantidad estimada de usuarios impactados
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteRegistroDTOBuilder impactoEstimadoUsuarios(Integer impactoEstimadoUsuarios) {
            this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
            return this;
        }

        /**
         * Construye la instancia con los valores acumulados en el builder.
         *
         * @return un nuevo {@link IncidenteRegistroDTO}
         */
        public IncidenteRegistroDTO build() {
            return new IncidenteRegistroDTO(idEntidad, codigoCategoria, severidad, fechaHoraInicio,
                    servicioAfectado, descripcionDetallada, impactoEstimadoUsuarios);
        }
    }
}
