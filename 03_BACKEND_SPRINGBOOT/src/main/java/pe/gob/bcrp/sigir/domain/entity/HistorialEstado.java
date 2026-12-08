package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa una transición de estado de un {@link Incidente}.
 * <p>Se persiste en la tabla {@code historial_estados} y funciona como bitácora de auditoría
 * de tipo append-only: cada cambio de estado agrega un nuevo registro con el estado anterior,
 * el estado nuevo, el responsable y el comentario técnico. Los estados se guardan como texto
 * (nombre de {@link pe.gob.bcrp.sigir.domain.enums.EstadoIncidente}).</p>
 */
@Entity
@Table(name = "historial_estados")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial")
    private Long idHistorial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_incidente", nullable = false)
    private Incidente incidente;

    @Column(name = "estado_anterior", length = 25)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 25)
    private String estadoNuevo;

    @Column(name = "fecha_transicion", nullable = false)
    private LocalDateTime fechaTransicion;

    @Column(name = "usuario_responsable", nullable = false, length = 80)
    private String usuarioResponsable;

    @Column(name = "comentario_tecnico", nullable = false, columnDefinition = "TEXT")
    private String comentarioTecnico;

    /**
     * Constructor sin argumentos requerido por JPA.
     */
    public HistorialEstado() {
    }

    /**
     * Constructor completo.
     *
     * @param idHistorial identificador del registro
     * @param incidente incidente asociado
     * @param estadoAnterior nombre del estado previo; puede ser {@code null}
     * @param estadoNuevo nombre del nuevo estado
     * @param fechaTransicion fecha de la transición; si es {@code null} se asigna en {@link #prePersist()}
     * @param usuarioResponsable usuario responsable
     * @param comentarioTecnico comentario técnico de la transición
     */
    public HistorialEstado(Long idHistorial, Incidente incidente, String estadoAnterior, String estadoNuevo,
                           LocalDateTime fechaTransicion, String usuarioResponsable, String comentarioTecnico) {
        this.idHistorial = idHistorial;
        this.incidente = incidente;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.fechaTransicion = fechaTransicion;
        this.usuarioResponsable = usuarioResponsable;
        this.comentarioTecnico = comentarioTecnico;
    }

    /**
     * Callback JPA previo a la inserción: si {@code fechaTransicion} es {@code null}, la establece
     * con la fecha y hora actuales.
     */
    @PrePersist
    public void prePersist() {
        if (this.fechaTransicion == null) {
            this.fechaTransicion = LocalDateTime.now();
        }
    }

    /**
     * Crea un nuevo builder para construir instancias de {@link HistorialEstado}.
     *
     * @return un builder con los valores por defecto de la entidad
     */
    public static HistorialEstadoBuilder builder() {
        return new HistorialEstadoBuilder();
    }

    /**
     * Devuelve el identificador único del registro de historial (clave primaria autogenerada).
     *
     * @return el identificador único del registro de historial (clave primaria autogenerada)
     */
    public Long getIdHistorial() {
        return idHistorial;
    }

    /**
     * Establece el identificador único del registro de historial (clave primaria autogenerada).
     *
     * @param idHistorial el identificador único del registro de historial (clave primaria autogenerada)
     */
    public void setIdHistorial(Long idHistorial) {
        this.idHistorial = idHistorial;
    }

    /**
     * Devuelve el incidente al que pertenece la transición.
     *
     * @return el incidente al que pertenece la transición
     */
    public Incidente getIncidente() {
        return incidente;
    }

    /**
     * Establece el incidente al que pertenece la transición.
     *
     * @param incidente el incidente al que pertenece la transición
     */
    public void setIncidente(Incidente incidente) {
        this.incidente = incidente;
    }

    /**
     * Devuelve el nombre del estado previo (es {@code null} en la primera transición).
     *
     * @return el nombre del estado previo (es {@code null} en la primera transición)
     */
    public String getEstadoAnterior() {
        return estadoAnterior;
    }

    /**
     * Establece el nombre del estado previo (es {@code null} en la primera transición).
     *
     * @param estadoAnterior el nombre del estado previo (es {@code null} en la primera transición)
     */
    public void setEstadoAnterior(String estadoAnterior) {
        this.estadoAnterior = estadoAnterior;
    }

    /**
     * Devuelve el nombre del estado al que transita el incidente.
     *
     * @return el nombre del estado al que transita el incidente
     */
    public String getEstadoNuevo() {
        return estadoNuevo;
    }

    /**
     * Establece el nombre del estado al que transita el incidente.
     *
     * @param estadoNuevo el nombre del estado al que transita el incidente
     */
    public void setEstadoNuevo(String estadoNuevo) {
        this.estadoNuevo = estadoNuevo;
    }

    /**
     * Devuelve la fecha y hora en que ocurrió la transición.
     *
     * @return la fecha y hora en que ocurrió la transición
     */
    public LocalDateTime getFechaTransicion() {
        return fechaTransicion;
    }

    /**
     * Establece la fecha y hora en que ocurrió la transición.
     *
     * @param fechaTransicion la fecha y hora en que ocurrió la transición
     */
    public void setFechaTransicion(LocalDateTime fechaTransicion) {
        this.fechaTransicion = fechaTransicion;
    }

    /**
     * Devuelve el usuario responsable de la transición.
     *
     * @return el usuario responsable de la transición
     */
    public String getUsuarioResponsable() {
        return usuarioResponsable;
    }

    /**
     * Establece el usuario responsable de la transición.
     *
     * @param usuarioResponsable el usuario responsable de la transición
     */
    public void setUsuarioResponsable(String usuarioResponsable) {
        this.usuarioResponsable = usuarioResponsable;
    }

    /**
     * Devuelve el comentario técnico que justifica la transición.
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
     * Builder fluido para construir instancias de {@link HistorialEstado}.
     */
    public static class HistorialEstadoBuilder {
        private Long idHistorial;
        private Incidente incidente;
        private String estadoAnterior;
        private String estadoNuevo;
        private LocalDateTime fechaTransicion;
        private String usuarioResponsable;
        private String comentarioTecnico;

        /**
         * Constructor de acceso restringido al paquete; se obtiene mediante {@link HistorialEstado#builder()}.
         */
        HistorialEstadoBuilder() {
        }

        /**
         * Define el identificador único del registro de historial (clave primaria autogenerada) en el builder.
         *
         * @param idHistorial el identificador único del registro de historial (clave primaria autogenerada)
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder idHistorial(Long idHistorial) {
            this.idHistorial = idHistorial;
            return this;
        }

        /**
         * Define el incidente al que pertenece la transición en el builder.
         *
         * @param incidente el incidente al que pertenece la transición
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder incidente(Incidente incidente) {
            this.incidente = incidente;
            return this;
        }

        /**
         * Define el nombre del estado previo (es {@code null} en la primera transición) en el builder.
         *
         * @param estadoAnterior el nombre del estado previo (es {@code null} en la primera transición)
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder estadoAnterior(String estadoAnterior) {
            this.estadoAnterior = estadoAnterior;
            return this;
        }

        /**
         * Define el nombre del estado al que transita el incidente en el builder.
         *
         * @param estadoNuevo el nombre del estado al que transita el incidente
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder estadoNuevo(String estadoNuevo) {
            this.estadoNuevo = estadoNuevo;
            return this;
        }

        /**
         * Define la fecha y hora en que ocurrió la transición en el builder.
         *
         * @param fechaTransicion la fecha y hora en que ocurrió la transición
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder fechaTransicion(LocalDateTime fechaTransicion) {
            this.fechaTransicion = fechaTransicion;
            return this;
        }

        /**
         * Define el usuario responsable de la transición en el builder.
         *
         * @param usuarioResponsable el usuario responsable de la transición
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder usuarioResponsable(String usuarioResponsable) {
            this.usuarioResponsable = usuarioResponsable;
            return this;
        }

        /**
         * Define el comentario técnico que justifica la transición en el builder.
         *
         * @param comentarioTecnico el comentario técnico que justifica la transición
         * @return el propio builder, para encadenar llamadas
         */
        public HistorialEstadoBuilder comentarioTecnico(String comentarioTecnico) {
            this.comentarioTecnico = comentarioTecnico;
            return this;
        }

        /**
         * Construye el {@link HistorialEstado} con los valores acumulados en el builder.
         *
         * @return una nueva instancia de {@link HistorialEstado}
         */
        public HistorialEstado build() {
            return new HistorialEstado(idHistorial, incidente, estadoAnterior, estadoNuevo, fechaTransicion, usuarioResponsable, comentarioTecnico);
        }
    }
}
