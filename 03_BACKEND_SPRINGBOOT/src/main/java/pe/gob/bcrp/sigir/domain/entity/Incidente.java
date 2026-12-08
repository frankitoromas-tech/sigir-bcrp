package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.*;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.OrigenDeteccion;
import pe.gob.bcrp.sigir.domain.enums.Severidad;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad JPA central del sistema: representa un incidente regulatorio de una entidad financiera
 * sobre el Switch CCE (Circular BCRP N.° 0014-2023).
 * <p>Se persiste en la tabla {@code incidentes}. Se asocia con una {@link EntidadFinanciera} y una
 * {@link CategoriaIncidente}, registra severidad, origen de detección y estado actual (inicialmente
 * {@link pe.gob.bcrp.sigir.domain.enums.EstadoIncidente#REGISTRADO}), y mantiene la lista de
 * transiciones {@link HistorialEstado} con cascada y eliminación de huérfanos.</p>
 */
@Entity
@Table(name = "incidentes")
public class Incidente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_incidente")
    private Long idIncidente;

    @Column(name = "codigo_ticket", nullable = false, unique = true, length = 30)
    private String codigoTicket;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_entidad", nullable = false)
    private EntidadFinanciera entidad;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_categoria", nullable = false)
    private CategoriaIncidente categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "severidad", nullable = false, length = 15)
    private Severidad severidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen_deteccion", nullable = false, length = 20)
    private OrigenDeteccion origenDeteccion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_actual", nullable = false, length = 25)
    private EstadoIncidente estadoActual = EstadoIncidente.REGISTRADO;

    @Column(name = "fecha_hora_inicio", nullable = false)
    private LocalDateTime fechaHoraInicio;

    @Column(name = "fecha_hora_deteccion", nullable = false)
    private LocalDateTime fechaHoraDeteccion;

    @Column(name = "fecha_hora_solucion")
    private LocalDateTime fechaHoraSolucion;

    @Column(name = "servicio_afectado", nullable = false, length = 100)
    private String servicioAfectado;

    @Column(name = "descripcion_detallada", nullable = false, columnDefinition = "TEXT")
    private String descripcionDetallada;

    @Column(name = "impacto_estimado_usuarios", nullable = false)
    private Integer impactoEstimadoUsuarios = 0;

    @Column(name = "usuario_creador", nullable = false, length = 80)
    private String usuarioCreador;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @OneToMany(mappedBy = "incidente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<HistorialEstado> historial = new ArrayList<>();

    /**
     * Constructor sin argumentos requerido por JPA.
     */
    public Incidente() {
    }

    /**
     * Constructor completo. Si {@code estadoActual} es {@code null} se asume
     * {@link pe.gob.bcrp.sigir.domain.enums.EstadoIncidente#REGISTRADO}; si {@code impactoEstimadoUsuarios}
     * es {@code null} se asume 0; si {@code historial} es {@code null} se usa una lista vacía.
     *
     * @param idIncidente identificador del incidente
     * @param codigoTicket código de ticket único
     * @param entidad entidad financiera afectada
     * @param categoria categoría normativa
     * @param severidad severidad del incidente
     * @param origenDeteccion origen de la detección
     * @param estadoActual estado actual; {@code null} equivale a {@code REGISTRADO}
     * @param fechaHoraInicio fecha y hora de inicio
     * @param fechaHoraDeteccion fecha y hora de detección
     * @param fechaHoraSolucion fecha y hora de solución; puede ser {@code null}
     * @param servicioAfectado servicio afectado
     * @param descripcionDetallada descripción detallada
     * @param impactoEstimadoUsuarios usuarios impactados; {@code null} equivale a 0
     * @param usuarioCreador usuario creador
     * @param fechaCreacion fecha de creación; si es {@code null} se asigna en {@link #prePersist()}
     * @param historial historial de transiciones; {@code null} equivale a una lista vacía
     */
    public Incidente(Long idIncidente, String codigoTicket, EntidadFinanciera entidad, CategoriaIncidente categoria,
                     Severidad severidad, OrigenDeteccion origenDeteccion, EstadoIncidente estadoActual,
                     LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraDeteccion, LocalDateTime fechaHoraSolucion,
                     String servicioAfectado, String descripcionDetallada, Integer impactoEstimadoUsuarios,
                     String usuarioCreador, LocalDateTime fechaCreacion, List<HistorialEstado> historial) {
        this.idIncidente = idIncidente;
        this.codigoTicket = codigoTicket;
        this.entidad = entidad;
        this.categoria = categoria;
        this.severidad = severidad;
        this.origenDeteccion = origenDeteccion;
        this.estadoActual = estadoActual != null ? estadoActual : EstadoIncidente.REGISTRADO;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraDeteccion = fechaHoraDeteccion;
        this.fechaHoraSolucion = fechaHoraSolucion;
        this.servicioAfectado = servicioAfectado;
        this.descripcionDetallada = descripcionDetallada;
        this.impactoEstimadoUsuarios = impactoEstimadoUsuarios != null ? impactoEstimadoUsuarios : 0;
        this.usuarioCreador = usuarioCreador;
        this.fechaCreacion = fechaCreacion;
        this.historial = historial != null ? historial : new ArrayList<>();
    }

    /**
     * Callback JPA previo a la inserción: si {@code fechaCreacion} es {@code null}, la establece
     * con la fecha y hora actuales.
     */
    @PrePersist
    public void prePersist() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
    }

    /**
     * Agrega al historial del incidente un nuevo {@link HistorialEstado} que registra una transición
     * de estado, con la fecha y hora actuales. No modifica {@code estadoActual}; solo añade el
     * registro a la lista {@code historial}.
     *
     * @param anterior estado previo; si es {@code null} el estado anterior se guarda como {@code null}
     * @param nuevo estado al que transita el incidente; no debe ser {@code null} (se usa su nombre)
     * @param usuario usuario responsable de la transición
     * @param motivo comentario técnico que justifica la transición
     */
    public void agregarHistorial(EstadoIncidente anterior, EstadoIncidente nuevo, String usuario, String motivo) {
        HistorialEstado h = HistorialEstado.builder()
                .incidente(this)
                .estadoAnterior(anterior != null ? anterior.name() : null)
                .estadoNuevo(nuevo.name())
                .fechaTransicion(LocalDateTime.now())
                .usuarioResponsable(usuario)
                .comentarioTecnico(motivo)
                .build();
        this.historial.add(h);
    }

    /**
     * Crea un nuevo builder para construir instancias de {@link Incidente}.
     *
     * @return un builder con los valores por defecto de la entidad
     */
    public static IncidenteBuilder builder() {
        return new IncidenteBuilder();
    }

    /**
     * Devuelve el identificador único del incidente (clave primaria autogenerada).
     *
     * @return el identificador único del incidente (clave primaria autogenerada)
     */
    public Long getIdIncidente() {
        return idIncidente;
    }

    /**
     * Establece el identificador único del incidente (clave primaria autogenerada).
     *
     * @param idIncidente el identificador único del incidente (clave primaria autogenerada)
     */
    public void setIdIncidente(Long idIncidente) {
        this.idIncidente = idIncidente;
    }

    /**
     * Devuelve el código de ticket único del incidente (máximo 30 caracteres).
     *
     * @return el código de ticket único del incidente (máximo 30 caracteres)
     */
    public String getCodigoTicket() {
        return codigoTicket;
    }

    /**
     * Establece el código de ticket único del incidente (máximo 30 caracteres).
     *
     * @param codigoTicket el código de ticket único del incidente (máximo 30 caracteres)
     */
    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
    }

    /**
     * Devuelve la entidad financiera afectada.
     *
     * @return la entidad financiera afectada
     */
    public EntidadFinanciera getEntidad() {
        return entidad;
    }

    /**
     * Establece la entidad financiera afectada.
     *
     * @param entidad la entidad financiera afectada
     */
    public void setEntidad(EntidadFinanciera entidad) {
        this.entidad = entidad;
    }

    /**
     * Devuelve la categoría normativa del incidente.
     *
     * @return la categoría normativa del incidente
     */
    public CategoriaIncidente getCategoria() {
        return categoria;
    }

    /**
     * Establece la categoría normativa del incidente.
     *
     * @param categoria la categoría normativa del incidente
     */
    public void setCategoria(CategoriaIncidente categoria) {
        this.categoria = categoria;
    }

    /**
     * Devuelve la severidad del incidente.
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
     * Devuelve el origen por el que se detectó el incidente.
     *
     * @return el origen por el que se detectó el incidente
     */
    public OrigenDeteccion getOrigenDeteccion() {
        return origenDeteccion;
    }

    /**
     * Establece el origen por el que se detectó el incidente.
     *
     * @param origenDeteccion el origen por el que se detectó el incidente
     */
    public void setOrigenDeteccion(OrigenDeteccion origenDeteccion) {
        this.origenDeteccion = origenDeteccion;
    }

    /**
     * Devuelve el estado actual del incidente.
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
     * Devuelve la fecha y hora de inicio del incidente.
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
     * Devuelve la fecha y hora en que se detectó el incidente.
     *
     * @return la fecha y hora en que se detectó el incidente
     */
    public LocalDateTime getFechaHoraDeteccion() {
        return fechaHoraDeteccion;
    }

    /**
     * Establece la fecha y hora en que se detectó el incidente.
     *
     * @param fechaHoraDeteccion la fecha y hora en que se detectó el incidente
     */
    public void setFechaHoraDeteccion(LocalDateTime fechaHoraDeteccion) {
        this.fechaHoraDeteccion = fechaHoraDeteccion;
    }

    /**
     * Devuelve la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva).
     *
     * @return la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva)
     */
    public LocalDateTime getFechaHoraSolucion() {
        return fechaHoraSolucion;
    }

    /**
     * Establece la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva).
     *
     * @param fechaHoraSolucion la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva)
     */
    public void setFechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
        this.fechaHoraSolucion = fechaHoraSolucion;
    }

    /**
     * Devuelve el nombre del servicio afectado.
     *
     * @return el nombre del servicio afectado
     */
    public String getServicioAfectado() {
        return servicioAfectado;
    }

    /**
     * Establece el nombre del servicio afectado.
     *
     * @param servicioAfectado el nombre del servicio afectado
     */
    public void setServicioAfectado(String servicioAfectado) {
        this.servicioAfectado = servicioAfectado;
    }

    /**
     * Devuelve la descripción detallada del incidente.
     *
     * @return la descripción detallada del incidente
     */
    public String getDescripcionDetallada() {
        return descripcionDetallada;
    }

    /**
     * Establece la descripción detallada del incidente.
     *
     * @param descripcionDetallada la descripción detallada del incidente
     */
    public void setDescripcionDetallada(String descripcionDetallada) {
        this.descripcionDetallada = descripcionDetallada;
    }

    /**
     * Devuelve el impacto estimado en cantidad de usuarios.
     *
     * @return el impacto estimado en cantidad de usuarios
     */
    public Integer getImpactoEstimadoUsuarios() {
        return impactoEstimadoUsuarios;
    }

    /**
     * Establece el impacto estimado en cantidad de usuarios.
     *
     * @param impactoEstimadoUsuarios el impacto estimado en cantidad de usuarios
     */
    public void setImpactoEstimadoUsuarios(Integer impactoEstimadoUsuarios) {
        this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
    }

    /**
     * Devuelve el usuario que creó el incidente.
     *
     * @return el usuario que creó el incidente
     */
    public String getUsuarioCreador() {
        return usuarioCreador;
    }

    /**
     * Establece el usuario que creó el incidente.
     *
     * @param usuarioCreador el usuario que creó el incidente
     */
    public void setUsuarioCreador(String usuarioCreador) {
        this.usuarioCreador = usuarioCreador;
    }

    /**
     * Devuelve la fecha y hora de creación del registro.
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
     * Devuelve la lista de transiciones de estado del incidente.
     *
     * @return la lista de transiciones de estado del incidente
     */
    public List<HistorialEstado> getHistorial() {
        return historial;
    }

    /**
     * Establece la lista de transiciones de estado del incidente.
     *
     * @param historial la lista de transiciones de estado del incidente
     */
    public void setHistorial(List<HistorialEstado> historial) {
        this.historial = historial;
    }

    /**
     * Builder fluido para construir instancias de {@link Incidente}.
     */
    public static class IncidenteBuilder {
        private Long idIncidente;
        private String codigoTicket;
        private EntidadFinanciera entidad;
        private CategoriaIncidente categoria;
        private Severidad severidad;
        private OrigenDeteccion origenDeteccion;
        private EstadoIncidente estadoActual = EstadoIncidente.REGISTRADO;
        private LocalDateTime fechaHoraInicio;
        private LocalDateTime fechaHoraDeteccion;
        private LocalDateTime fechaHoraSolucion;
        private String servicioAfectado;
        private String descripcionDetallada;
        private Integer impactoEstimadoUsuarios = 0;
        private String usuarioCreador;
        private LocalDateTime fechaCreacion;
        private List<HistorialEstado> historial = new ArrayList<>();

        /**
         * Constructor de acceso restringido al paquete; se obtiene mediante {@link Incidente#builder()}.
         */
        IncidenteBuilder() {
        }

        /**
         * Define el identificador único del incidente (clave primaria autogenerada) en el builder.
         *
         * @param idIncidente el identificador único del incidente (clave primaria autogenerada)
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder idIncidente(Long idIncidente) {
            this.idIncidente = idIncidente;
            return this;
        }

        /**
         * Define el código de ticket único del incidente (máximo 30 caracteres) en el builder.
         *
         * @param codigoTicket el código de ticket único del incidente (máximo 30 caracteres)
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder codigoTicket(String codigoTicket) {
            this.codigoTicket = codigoTicket;
            return this;
        }

        /**
         * Define la entidad financiera afectada en el builder.
         *
         * @param entidad la entidad financiera afectada
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder entidad(EntidadFinanciera entidad) {
            this.entidad = entidad;
            return this;
        }

        /**
         * Define la categoría normativa del incidente en el builder.
         *
         * @param categoria la categoría normativa del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder categoria(CategoriaIncidente categoria) {
            this.categoria = categoria;
            return this;
        }

        /**
         * Define la severidad del incidente en el builder.
         *
         * @param severidad la severidad del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder severidad(Severidad severidad) {
            this.severidad = severidad;
            return this;
        }

        /**
         * Define el origen por el que se detectó el incidente en el builder.
         *
         * @param origenDeteccion el origen por el que se detectó el incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder origenDeteccion(OrigenDeteccion origenDeteccion) {
            this.origenDeteccion = origenDeteccion;
            return this;
        }

        /**
         * Define el estado actual del incidente en el builder.
         *
         * @param estadoActual el estado actual del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder estadoActual(EstadoIncidente estadoActual) {
            this.estadoActual = estadoActual;
            return this;
        }

        /**
         * Define la fecha y hora de inicio del incidente en el builder.
         *
         * @param fechaHoraInicio la fecha y hora de inicio del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder fechaHoraInicio(LocalDateTime fechaHoraInicio) {
            this.fechaHoraInicio = fechaHoraInicio;
            return this;
        }

        /**
         * Define la fecha y hora en que se detectó el incidente en el builder.
         *
         * @param fechaHoraDeteccion la fecha y hora en que se detectó el incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder fechaHoraDeteccion(LocalDateTime fechaHoraDeteccion) {
            this.fechaHoraDeteccion = fechaHoraDeteccion;
            return this;
        }

        /**
         * Define la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva) en el builder.
         *
         * @param fechaHoraSolucion la fecha y hora de solución del incidente (es {@code null} mientras no se resuelva)
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder fechaHoraSolucion(LocalDateTime fechaHoraSolucion) {
            this.fechaHoraSolucion = fechaHoraSolucion;
            return this;
        }

        /**
         * Define el nombre del servicio afectado en el builder.
         *
         * @param servicioAfectado el nombre del servicio afectado
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder servicioAfectado(String servicioAfectado) {
            this.servicioAfectado = servicioAfectado;
            return this;
        }

        /**
         * Define la descripción detallada del incidente en el builder.
         *
         * @param descripcionDetallada la descripción detallada del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder descripcionDetallada(String descripcionDetallada) {
            this.descripcionDetallada = descripcionDetallada;
            return this;
        }

        /**
         * Define el impacto estimado en cantidad de usuarios en el builder.
         *
         * @param impactoEstimadoUsuarios el impacto estimado en cantidad de usuarios
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder impactoEstimadoUsuarios(Integer impactoEstimadoUsuarios) {
            this.impactoEstimadoUsuarios = impactoEstimadoUsuarios;
            return this;
        }

        /**
         * Define el usuario que creó el incidente en el builder.
         *
         * @param usuarioCreador el usuario que creó el incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder usuarioCreador(String usuarioCreador) {
            this.usuarioCreador = usuarioCreador;
            return this;
        }

        /**
         * Define la fecha y hora de creación del registro en el builder.
         *
         * @param fechaCreacion la fecha y hora de creación del registro
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder fechaCreacion(LocalDateTime fechaCreacion) {
            this.fechaCreacion = fechaCreacion;
            return this;
        }

        /**
         * Define la lista de transiciones de estado del incidente en el builder.
         *
         * @param historial la lista de transiciones de estado del incidente
         * @return el propio builder, para encadenar llamadas
         */
        public IncidenteBuilder historial(List<HistorialEstado> historial) {
            this.historial = historial;
            return this;
        }

        /**
         * Construye el {@link Incidente} con los valores acumulados en el builder.
         *
         * @return una nueva instancia de {@link Incidente}
         */
        public Incidente build() {
            return new Incidente(idIncidente, codigoTicket, entidad, categoria, severidad, origenDeteccion,
                    estadoActual, fechaHoraInicio, fechaHoraDeteccion, fechaHoraSolucion, servicioAfectado,
                    descripcionDetallada, impactoEstimadoUsuarios, usuarioCreador, fechaCreacion, historial);
        }
    }
}
