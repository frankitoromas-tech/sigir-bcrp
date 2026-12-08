package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa un reporte regulatorio (SFT) generado para el BCRP.
 * <p>Se persiste en la tabla {@code reportes_regulatorios_bcrp}. Guarda el número de envío
 * único, el nombre del archivo, el total de registros, el contenido en texto plano y su hash
 * SHA-256 para verificar la integridad, además del estado de envío (por defecto
 * {@code PENDIENTE}) y el usuario generador.</p>
 */
@Entity
@Table(name = "reportes_regulatorios_bcrp")
public class ReporteBCRP {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Long idReporte;

    @Column(name = "numero_envio", nullable = false, unique = true, length = 40)
    private String numeroEnvio;

    @Column(name = "fecha_generacion", nullable = false)
    private LocalDateTime fechaGeneracion;

    @Column(name = "nombre_archivo", nullable = false, length = 120)
    private String nombreArchivo;

    @Column(name = "total_registros", nullable = false)
    private Integer totalRegistros;

    @Column(name = "hash_sha256", nullable = false, length = 64)
    private String hashSha256;

    @Column(name = "estado_envio", nullable = false, length = 20)
    private String estadoEnvio = "PENDIENTE";

    @Column(name = "contenido_plano", nullable = false, columnDefinition = "TEXT")
    private String contenidoPlano;

    @Column(name = "usuario_generador", nullable = false, length = 80)
    private String usuarioGenerador;

    /**
     * Constructor sin argumentos requerido por JPA.
     */
    public ReporteBCRP() {
    }

    /**
     * Constructor completo. Si {@code estadoEnvio} es {@code null} se asume {@code "PENDIENTE"}.
     *
     * @param idReporte identificador del reporte
     * @param numeroEnvio número de envío único
     * @param fechaGeneracion fecha de generación; si es {@code null} se asigna en {@link #prePersist()}
     * @param nombreArchivo nombre del archivo
     * @param totalRegistros total de registros del reporte
     * @param hashSha256 hash SHA-256 del contenido
     * @param estadoEnvio estado de envío; {@code null} equivale a {@code "PENDIENTE"}
     * @param contenidoPlano contenido en texto plano
     * @param usuarioGenerador usuario generador
     */
    public ReporteBCRP(Long idReporte, String numeroEnvio, LocalDateTime fechaGeneracion, String nombreArchivo,
                       Integer totalRegistros, String hashSha256, String estadoEnvio, String contenidoPlano,
                       String usuarioGenerador) {
        this.idReporte = idReporte;
        this.numeroEnvio = numeroEnvio;
        this.fechaGeneracion = fechaGeneracion;
        this.nombreArchivo = nombreArchivo;
        this.totalRegistros = totalRegistros;
        this.hashSha256 = hashSha256;
        this.estadoEnvio = estadoEnvio != null ? estadoEnvio : "PENDIENTE";
        this.contenidoPlano = contenidoPlano;
        this.usuarioGenerador = usuarioGenerador;
    }

    /**
     * Callback JPA previo a la inserción: si {@code fechaGeneracion} es {@code null}, la establece
     * con la fecha y hora actuales.
     */
    @PrePersist
    public void prePersist() {
        if (this.fechaGeneracion == null) {
            this.fechaGeneracion = LocalDateTime.now();
        }
    }

    /**
     * Crea un nuevo builder para construir instancias de {@link ReporteBCRP}.
     *
     * @return un builder con los valores por defecto de la entidad
     */
    public static ReporteBCRPBuilder builder() {
        return new ReporteBCRPBuilder();
    }

    /**
     * Devuelve el identificador único del reporte (clave primaria autogenerada).
     *
     * @return el identificador único del reporte (clave primaria autogenerada)
     */
    public Long getIdReporte() {
        return idReporte;
    }

    /**
     * Establece el identificador único del reporte (clave primaria autogenerada).
     *
     * @param idReporte el identificador único del reporte (clave primaria autogenerada)
     */
    public void setIdReporte(Long idReporte) {
        this.idReporte = idReporte;
    }

    /**
     * Devuelve el número de envío único del reporte (máximo 40 caracteres).
     *
     * @return el número de envío único del reporte (máximo 40 caracteres)
     */
    public String getNumeroEnvio() {
        return numeroEnvio;
    }

    /**
     * Establece el número de envío único del reporte (máximo 40 caracteres).
     *
     * @param numeroEnvio el número de envío único del reporte (máximo 40 caracteres)
     */
    public void setNumeroEnvio(String numeroEnvio) {
        this.numeroEnvio = numeroEnvio;
    }

    /**
     * Devuelve la fecha y hora de generación del reporte.
     *
     * @return la fecha y hora de generación del reporte
     */
    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    /**
     * Establece la fecha y hora de generación del reporte.
     *
     * @param fechaGeneracion la fecha y hora de generación del reporte
     */
    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    /**
     * Devuelve el nombre del archivo del reporte.
     *
     * @return el nombre del archivo del reporte
     */
    public String getNombreArchivo() {
        return nombreArchivo;
    }

    /**
     * Establece el nombre del archivo del reporte.
     *
     * @param nombreArchivo el nombre del archivo del reporte
     */
    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    /**
     * Devuelve el total de registros incluidos en el reporte.
     *
     * @return el total de registros incluidos en el reporte
     */
    public Integer getTotalRegistros() {
        return totalRegistros;
    }

    /**
     * Establece el total de registros incluidos en el reporte.
     *
     * @param totalRegistros el total de registros incluidos en el reporte
     */
    public void setTotalRegistros(Integer totalRegistros) {
        this.totalRegistros = totalRegistros;
    }

    /**
     * Devuelve el hash SHA-256 (64 caracteres) del contenido del reporte.
     *
     * @return el hash SHA-256 (64 caracteres) del contenido del reporte
     */
    public String getHashSha256() {
        return hashSha256;
    }

    /**
     * Establece el hash SHA-256 (64 caracteres) del contenido del reporte.
     *
     * @param hashSha256 el hash SHA-256 (64 caracteres) del contenido del reporte
     */
    public void setHashSha256(String hashSha256) {
        this.hashSha256 = hashSha256;
    }

    /**
     * Devuelve el estado de envío del reporte.
     *
     * @return el estado de envío del reporte
     */
    public String getEstadoEnvio() {
        return estadoEnvio;
    }

    /**
     * Establece el estado de envío del reporte.
     *
     * @param estadoEnvio el estado de envío del reporte
     */
    public void setEstadoEnvio(String estadoEnvio) {
        this.estadoEnvio = estadoEnvio;
    }

    /**
     * Devuelve el contenido en texto plano del reporte.
     *
     * @return el contenido en texto plano del reporte
     */
    public String getContenidoPlano() {
        return contenidoPlano;
    }

    /**
     * Establece el contenido en texto plano del reporte.
     *
     * @param contenidoPlano el contenido en texto plano del reporte
     */
    public void setContenidoPlano(String contenidoPlano) {
        this.contenidoPlano = contenidoPlano;
    }

    /**
     * Devuelve el usuario que generó el reporte.
     *
     * @return el usuario que generó el reporte
     */
    public String getUsuarioGenerador() {
        return usuarioGenerador;
    }

    /**
     * Establece el usuario que generó el reporte.
     *
     * @param usuarioGenerador el usuario que generó el reporte
     */
    public void setUsuarioGenerador(String usuarioGenerador) {
        this.usuarioGenerador = usuarioGenerador;
    }

    /**
     * Builder fluido para construir instancias de {@link ReporteBCRP}.
     */
    public static class ReporteBCRPBuilder {
        private Long idReporte;
        private String numeroEnvio;
        private LocalDateTime fechaGeneracion;
        private String nombreArchivo;
        private Integer totalRegistros;
        private String hashSha256;
        private String estadoEnvio = "PENDIENTE";
        private String contenidoPlano;
        private String usuarioGenerador;

        /**
         * Constructor de acceso restringido al paquete; se obtiene mediante {@link ReporteBCRP#builder()}.
         */
        ReporteBCRPBuilder() {
        }

        /**
         * Define el identificador único del reporte (clave primaria autogenerada) en el builder.
         *
         * @param idReporte el identificador único del reporte (clave primaria autogenerada)
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder idReporte(Long idReporte) {
            this.idReporte = idReporte;
            return this;
        }

        /**
         * Define el número de envío único del reporte (máximo 40 caracteres) en el builder.
         *
         * @param numeroEnvio el número de envío único del reporte (máximo 40 caracteres)
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder numeroEnvio(String numeroEnvio) {
            this.numeroEnvio = numeroEnvio;
            return this;
        }

        /**
         * Define la fecha y hora de generación del reporte en el builder.
         *
         * @param fechaGeneracion la fecha y hora de generación del reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder fechaGeneracion(LocalDateTime fechaGeneracion) {
            this.fechaGeneracion = fechaGeneracion;
            return this;
        }

        /**
         * Define el nombre del archivo del reporte en el builder.
         *
         * @param nombreArchivo el nombre del archivo del reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder nombreArchivo(String nombreArchivo) {
            this.nombreArchivo = nombreArchivo;
            return this;
        }

        /**
         * Define el total de registros incluidos en el reporte en el builder.
         *
         * @param totalRegistros el total de registros incluidos en el reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder totalRegistros(Integer totalRegistros) {
            this.totalRegistros = totalRegistros;
            return this;
        }

        /**
         * Define el hash SHA-256 (64 caracteres) del contenido del reporte en el builder.
         *
         * @param hashSha256 el hash SHA-256 (64 caracteres) del contenido del reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder hashSha256(String hashSha256) {
            this.hashSha256 = hashSha256;
            return this;
        }

        /**
         * Define el estado de envío del reporte en el builder.
         *
         * @param estadoEnvio el estado de envío del reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder estadoEnvio(String estadoEnvio) {
            this.estadoEnvio = estadoEnvio;
            return this;
        }

        /**
         * Define el contenido en texto plano del reporte en el builder.
         *
         * @param contenidoPlano el contenido en texto plano del reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder contenidoPlano(String contenidoPlano) {
            this.contenidoPlano = contenidoPlano;
            return this;
        }

        /**
         * Define el usuario que generó el reporte en el builder.
         *
         * @param usuarioGenerador el usuario que generó el reporte
         * @return el propio builder, para encadenar llamadas
         */
        public ReporteBCRPBuilder usuarioGenerador(String usuarioGenerador) {
            this.usuarioGenerador = usuarioGenerador;
            return this;
        }

        /**
         * Construye el {@link ReporteBCRP} con los valores acumulados en el builder.
         *
         * @return una nueva instancia de {@link ReporteBCRP}
         */
        public ReporteBCRP build() {
            return new ReporteBCRP(idReporte, numeroEnvio, fechaGeneracion, nombreArchivo,
                    totalRegistros, hashSha256, estadoEnvio, contenidoPlano, usuarioGenerador);
        }
    }
}
