package pe.gob.bcrp.sigir.web.dto;

import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.OrigenDeteccion;
import pe.gob.bcrp.sigir.domain.enums.Severidad;

import java.time.LocalDateTime;

/**
 * DTO de salida con la representación completa de un incidente.
 *
 * <p>Es la respuesta de los endpoints de {@code /api/v1/incidentes} (listados, detalle, registro manual y
 * cambio de estado). Combina datos del incidente con los de su entidad y categoría.</p>
 */
public class IncidenteResponseDTO {
    private Long idIncidente;
    private String codigoTicket;
    private Long idEntidad;
    private String codigoBcrpEntidad;
    private String nombreEntidad;
    private String codigoCategoria;
    private String nombreCategoria;
    private Severidad severidad;
    private OrigenDeteccion origenDeteccion;
    private EstadoIncidente estadoActual;
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraDeteccion;
    private LocalDateTime fechaHoraSolucion;
    private String servicioAfectado;
    private String descripcionDetallada;
    private Integer impactoEstimadoUsuarios;
    private String usuarioCreador;
    private LocalDateTime fechaCreacion;

    /**
     * Construye un {@code IncidenteResponseDTO} vacío (requerido por Jackson y el binding de Spring).
     */
    public IncidenteResponseDTO() {
    }

    /**
     * Construye un {@code IncidenteResponseDTO} con todos sus campos.
     *
     * @param idIncidente el identificador interno del incidente
     * @param codigoTicket el código de ticket del incidente
     * @param idEntidad el identificador de la entidad afectada
     * @param codigoBcrpEntidad el código BCRP de la entidad afectada
     * @param nombreEntidad el nombre de la entidad afectada
     * @param codigoCategoria el código de la categoría del incidente
     * @param nombreCategoria el nombre de la categoría del incidente
     * @param severidad la severidad del incidente
     * @param origenDeteccion el origen de detección del incidente
     * @param estadoActual el estado actual del incidente
     * @param fechaHoraInicio la fecha y hora de inicio del incidente
     * @param fechaHoraDeteccion la fecha y hora de detección del incidente
     * @param fechaHoraSolucion la fecha y hora de solución del incidente
     * @param servicioAfectado el servicio o componente afectado
     * @param descripcionDetallada la descripción técnica detallada del incidente
     * @param impactoEstimadoUsuarios la cantidad estimada de usuarios impactados
     * @param usuarioCreador el usuario que registró el incidente
     * @param fechaCreacion la fecha y hora de creación del registro
     */
    public IncidenteResponseDTO(Long idIncidente, String codigoTicket, Long idEntidad, String codigoBcrpEntidad,
                                String nombreEntidad, String codigoCategoria, String nombreCategoria,
                                Severidad severidad, OrigenDeteccion origenDeteccion, EstadoIncidente estadoActual,
                                LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraDeteccion,
                                LocalDateTime fechaHoraSolucion, String servicioAfectado, String descripcionDetallada,
                                Integer impactoEstimadoUsuarios, String usuarioCreador, LocalDateTime fechaCreacion) {
        this.idIncidente = idIncidente;
        this.codigoTicket = codigoTicket;
        this.idEntidad = idEntidad;
        this.codigoBcrpEntidad = codigoBcrpEntidad;
        this.nombreEntidad = nombreEntidad;
        this.codigoCategoria = codigoCategoria;
        this.nombreCategoria = nombreCategoria;
        this.severidad = severidad;
        this.origenDeteccion = origenDeteccion;
        this.estadoActual = estadoActual;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraDeteccion = fechaHoraDeteccion;
        this.fechaHoraSolucion = fechaHoraSolucion;
        this.servicioAfectado = servicioAfectado;
        this.descripcionDetallada = descripcionDetallada;
        this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
        this.usuarioCreador = usuarioCreador;
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Crea un nuevo constructor fluido (builder) de este DTO.
     *
     * @return un {@link IncidenteResponseDTOBuilder} nuevo
     */
    public static IncidenteResponseDTOBuilder builder() {
        return new IncidenteResponseDTOBuilder();
    }

    /**
     * Obtiene el identificador interno del incidente.
     *
     * @return el identificador interno del incidente
     */
    public Long getIdIncidente() {
        return idIncidente;
    }

    /**
     * Establece el identificador interno del incidente.
     *
     * @param idIncidente el identificador interno del incidente
     */
    public void setIdIncidente(Long idIncidente) {
        this.idIncidente = idIncidente;
    }

    /**
     * Obtiene el código de ticket del incidente.
     *
     * @return el código de ticket del incidente
     */
    public String getCodigoTicket() {
        return codigoTicket;
    }

    /**
     * Establece el código de ticket del incidente.
     *
     * @param codigoTicket el código de ticket del incidente
     */
    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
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
     * Obtiene el código BCRP de la entidad afectada.
     *
     * @return el código BCRP de la entidad afectada
     */
    public String getCodigoBcrpEntidad() {
        return codigoBcrpEntidad;
    }

    /**
     * Establece el código BCRP de la entidad afectada.
     *
     * @param codigoBcrpEntidad el código BCRP de la entidad afectada
     */
    public void setCodigoBcrpEntidad(String codigoBcrpEntidad) {
        this.codigoBcrpEntidad = codigoBcrpEntidad;
    }

    /**
     * Obtiene el nombre de la entidad afectada.
     *
     * @return el nombre de la entidad afectada
     */
    public String getNombreEntidad() {
        return nombreEntidad;
    }

    /**
     * Establece el nombre de la entidad afectada.
     *
     * @param nombreEntidad el nombre de la entidad afectada
     */
    public void setNombreEntidad(String nombreEntidad) {
        this.nombreEntidad = nombreEntidad;
    }

    /**
     * Obtiene el código de la categoría del incidente.
     *
     * @return el código de la categoría del incidente
     */
    public String getCodigoCategoria() {
        return codigoCategoria;
    }

    /**
     * Establece el código de la categoría del incidente.
     *
     * @param codigoCategoria el código de la categoría del incidente
     */
    public void setCodigoCategoria(String codigoCategoria) {
        this.codigoCategoria = codigoCategoria;
    }

    /**
     * Obtiene el nombre de la categoría del incidente.
     *
     * @return el nombre de la categoría del incidente
     */
    public String getNombreCategoria() {
        return nombreCategoria;
    }

    /**
     * Establece el nombre de la categoría del incidente.
     *
     * @param nombreCategoria el nombre de la categoría del incidente
     */
    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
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
     * Obtiene el origen de detección del incidente.
     *
     * @return el origen de detección del incidente
     */
    public OrigenDeteccion getOrigenDeteccion() {
        return origenDeteccion;
    }

    /**
     * Establece el origen de detección del incidente.
     *
     * @param origenDeteccion el origen de detección del incidente
     */
    public void setOrigenDeteccion(OrigenDeteccion origenDeteccion) {
        this.origenDeteccion = origenDeteccion;
    }

    /**
     * Obtiene el estado actual del incidente.
     *
     * @return el estado actual del incidente
     */
    public EstadoIncidente getEstadoActual() {
        return estadoActual;
    }

    /**
     * Establece el estado actual del incidente.
     *
     * @param estadoActual el estado actual del incidente
     */
    public void setEstadoActual(EstadoIncidente estadoActual) {
        this.estadoActual = estadoActual;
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
     * Obtiene la fecha y hora de detección del incidente.
     *
     * @return la fecha y hora de detección del incidente
     */
    public LocalDateTime getFechaHoraDeteccion() {
        return fechaHoraDeteccion;
    }

    /**
     * Establece la fecha y hora de detección del incidente.
     *
     * @param fechaHoraDeteccion la fecha y hora de detección del incidente
     */
    public void setFechaHoraDeteccion(LocalDateTime fechaHoraDeteccion) {
        this.fechaHoraDeteccion = fechaHoraDeteccion;
    }

    /**
     * Obtiene la fecha y hora de solución del incidente.
     *
     * @return la fecha y hora de solución del incidente
     */
    public LocalDateTime getFechaHoraSolucion() {
        return fechaHoraSolucion;
    }

    /**
     * Establece la fecha y hora de solución del incidente.
     *
     * @param fechaHoraSolucion la fecha y hora de solución del incidente
     */
    public void setFechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
        this.fechaHoraSolucion = fechaHoraSolucion;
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
     * Obtiene el usuario que registró el incidente.
     *
     * @return el usuario que registró el incidente
     */
    public String getUsuarioCreador() {
        return usuarioCreador;
    }

    /**
     * Establece el usuario que registró el incidente.
     *
     * @param usuarioCreador el usuario que registró el incidente
     */
    public void setUsuarioCreador(String usuarioCreador) {
        this.usuarioCreador = usuarioCreador;
    }

    /**
     * Obtiene la fecha y hora de creación del registro.
     *
     * @return la fecha y hora de creación del registro
     */
    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    /**
     * Establece la fecha y hora de creación del registro.
     *
     * @param fechaCreacion la fecha y hora de creación del registro
     */
    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Builder fluido para {@link IncidenteResponseDTO}.
     */
    public static class IncidenteResponseDTOBuilder {
        private Long idIncidente;
        private String codigoTicket;
        private Long idEntidad;
        private String codigoBcrpEntidad;
        private String nombreEntidad;
        private String codigoCategoria;
        private String nombreCategoria;
        private Severidad severidad;
        private OrigenDeteccion origenDeteccion;
        private EstadoIncidente estadoActual;
        private LocalDateTime fechaHoraInicio;
        private LocalDateTime fechaHoraDeteccion;
        private LocalDateTime fechaHoraSolucion;
        private String servicioAfectado;
        private String descripcionDetallada;
        private Integer impactoEstimadoUsuarios;
        private String usuarioCreador;
        private LocalDateTime fechaCreacion;

        IncidenteResponseDTOBuilder() {
        }

        /**
         * Establece el identificador interno del incidente.
         *
         * @param idIncidente el identificador interno del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder idIncidente(Long idIncidente) {
            this.idIncidente = idIncidente;
            return this;
        }

        /**
         * Establece el código de ticket del incidente.
         *
         * @param codigoTicket el código de ticket del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder codigoTicket(String codigoTicket) {
            this.codigoTicket = codigoTicket;
            return this;
        }

        /**
         * Establece el identificador de la entidad afectada.
         *
         * @param idEntidad el identificador de la entidad afectada
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder idEntidad(Long idEntidad) {
            this.idEntidad = idEntidad;
            return this;
        }

        /**
         * Establece el código BCRP de la entidad afectada.
         *
         * @param codigoBcrpEntidad el código BCRP de la entidad afectada
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder codigoBcrpEntidad(String codigoBcrpEntidad) {
            this.codigoBcrpEntidad = codigoBcrpEntidad;
            return this;
        }

        /**
         * Establece el nombre de la entidad afectada.
         *
         * @param nombreEntidad el nombre de la entidad afectada
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder nombreEntidad(String nombreEntidad) {
            this.nombreEntidad = nombreEntidad;
            return this;
        }

        /**
         * Establece el código de la categoría del incidente.
         *
         * @param codigoCategoria el código de la categoría del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder codigoCategoria(String codigoCategoria) {
            this.codigoCategoria = codigoCategoria;
            return this;
        }

        /**
         * Establece el nombre de la categoría del incidente.
         *
         * @param nombreCategoria el nombre de la categoría del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder nombreCategoria(String nombreCategoria) {
            this.nombreCategoria = nombreCategoria;
            return this;
        }

        /**
         * Establece la severidad del incidente.
         *
         * @param severidad la severidad del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder severidad(Severidad severidad) {
            this.severidad = severidad;
            return this;
        }

        /**
         * Establece el origen de detección del incidente.
         *
         * @param origenDeteccion el origen de detección del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder origenDeteccion(OrigenDeteccion origenDeteccion) {
            this.origenDeteccion = origenDeteccion;
            return this;
        }

        /**
         * Establece el estado actual del incidente.
         *
         * @param estadoActual el estado actual del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder estadoActual(EstadoIncidente estadoActual) {
            this.estadoActual = estadoActual;
            return this;
        }

        /**
         * Establece la fecha y hora de inicio del incidente.
         *
         * @param fechaHoraInicio la fecha y hora de inicio del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder fechaHoraInicio(LocalDateTime fechaHoraInicio) {
            this.fechaHoraInicio = fechaHoraInicio;
            return this;
        }

        /**
         * Establece la fecha y hora de detección del incidente.
         *
         * @param fechaHoraDeteccion la fecha y hora de detección del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder fechaHoraDeteccion(LocalDateTime fechaHoraDeteccion) {
            this.fechaHoraDeteccion = fechaHoraDeteccion;
            return this;
        }

        /**
         * Establece la fecha y hora de solución del incidente.
         *
         * @param fechaHoraSolucion la fecha y hora de solución del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder fechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
            this.fechaHoraSolucion = fechaHoraSolucion;
            return this;
        }

        /**
         * Establece el servicio o componente afectado.
         *
         * @param servicioAfectado el servicio o componente afectado
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder servicioAfectado(String servicioAfectado) {
            this.servicioAfectado = servicioAfectado;
            return this;
        }

        /**
         * Establece la descripción técnica detallada del incidente.
         *
         * @param descripcionDetallada la descripción técnica detallada del incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder descripcionDetallada(String descripcionDetallada) {
            this.descripcionDetallada = descripcionDetallada;
            return this;
        }

        /**
         * Establece la cantidad estimada de usuarios impactados.
         *
         * @param impactoEstimadoUsuarios la cantidad estimada de usuarios impactados
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder impactoEstimadoUsuarios(Integer impactoEstimadoUsuarios) {
            this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
            return this;
        }

        /**
         * Establece el usuario que registró el incidente.
         *
         * @param usuarioCreador el usuario que registró el incidente
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder usuarioCreador(String usuarioCreador) {
            this.usuarioCreador = usuarioCreador;
            return this;
        }

        /**
         * Establece la fecha y hora de creación del registro.
         *
         * @param fechaCreacion la fecha y hora de creación del registro
         * @return este mismo builder, para encadenar llamadas
         */
        public IncidenteResponseDTOBuilder fechaCreacion(LocalDateTime fechaCreacion) {
            this.fechaCreacion = fechaCreacion;
            return this;
        }

        /**
         * Construye la instancia con los valores acumulados en el builder.
         *
         * @return un nuevo {@link IncidenteResponseDTO}
         */
        public IncidenteResponseDTO build() {
            return new IncidenteResponseDTO(idIncidente, codigoTicket, idEntidad, codigoBcrpEntidad,
                    nombreEntidad, codigoCategoria, nombreCategoria, severidad, origenDeteccion,
                    estadoActual, fechaHoraInicio, fechaHoraDeteccion, fechaHoraSolucion,
                    servicioAfectado, descripcionDetallada, impactoEstimadoUsuarios, usuarioCreador, fechaCreacion);
        }
    }
}
