package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa una entidad financiera participante del ecosistema de pagos
 * interoperables (por ejemplo, billeteras digitales y bancos conectados al Switch CCE).
 * <p>Se persiste en la tabla {@code entidades_financieras}. Almacena el código BCRP, los datos
 * comerciales, el canal interoperable y la configuración de monitoreo (URL de healthcheck y
 * frecuencia en segundos). Es referenciada por {@link Incidente}.</p>
 */
@Entity
@Table(name = "entidades_financieras")
public class EntidadFinanciera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_entidad")
    private Long idEntidad;

    @Column(name = "codigo_bcrp", nullable = false, unique = true, length = 10)
    private String codigoBcrp;

    @Column(name = "razon_social", nullable = false, length = 150)
    private String razonSocial;

    @Column(name = "nombre_comercial", nullable = false, length = 80)
    private String nombreComercial;

    @Column(name = "canal_interoperable", nullable = false, length = 60)
    private String canalInteroperable;

    @Column(name = "url_healthcheck", length = 255)
    private String urlHealthcheck;

    @Column(name = "frecuencia_monitoreo_seg", nullable = false)
    private Integer frecuenciaMonitoreoSeg = 30;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    /**
     * Constructor sin argumentos requerido por JPA.
     */
    public EntidadFinanciera() {
    }

    /**
     * Constructor completo. Si {@code frecuenciaMonitoreoSeg} es {@code null} se asume 30 segundos y
     * si {@code activo} es {@code null} se asume {@code true}.
     *
     * @param idEntidad identificador de la entidad
     * @param codigoBcrp código BCRP único
     * @param razonSocial razón social
     * @param nombreComercial nombre comercial
     * @param canalInteroperable canal interoperable
     * @param urlHealthcheck URL del healthcheck; puede ser {@code null}
     * @param frecuenciaMonitoreoSeg frecuencia de monitoreo en segundos; {@code null} equivale a 30
     * @param activo indicador de actividad; {@code null} equivale a {@code true}
     * @param fechaCreacion fecha de creación; si es {@code null} se asigna en {@link #prePersist()}
     */
    public EntidadFinanciera(Long idEntidad, String codigoBcrp, String razonSocial, String nombreComercial,
                            String canalInteroperable, String urlHealthcheck, Integer frecuenciaMonitoreoSeg,
                            Boolean activo, LocalDateTime fechaCreacion) {
        this.idEntidad = idEntidad;
        this.codigoBcrp = codigoBcrp;
        this.razonSocial = razonSocial;
        this.nombreComercial = nombreComercial;
        this.canalInteroperable = canalInteroperable;
        this.urlHealthcheck = urlHealthcheck;
        this.frecuenciaMonitoreoSeg = frecuenciaMonitoreoSeg != null ? frecuenciaMonitoreoSeg : 30;
        this.activo = activo != null ? activo : true;
        this.fechaCreacion = fechaCreacion;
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
     * Crea un nuevo builder para construir instancias de {@link EntidadFinanciera}.
     *
     * @return un builder con los valores por defecto de la entidad
     */
    public static EntidadFinancieraBuilder builder() {
        return new EntidadFinancieraBuilder();
    }

    /**
     * Devuelve el identificador único de la entidad (clave primaria autogenerada).
     *
     * @return el identificador único de la entidad (clave primaria autogenerada)
     */
    public Long getIdEntidad() {
        return idEntidad;
    }

    /**
     * Establece el identificador único de la entidad (clave primaria autogenerada).
     *
     * @param idEntidad el identificador único de la entidad (clave primaria autogenerada)
     */
    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }

    /**
     * Devuelve el código BCRP único de la entidad (máximo 10 caracteres).
     *
     * @return el código BCRP único de la entidad (máximo 10 caracteres)
     */
    public String getCodigoBcrp() {
        return codigoBcrp;
    }

    /**
     * Establece el código BCRP único de la entidad (máximo 10 caracteres).
     *
     * @param codigoBcrp el código BCRP único de la entidad (máximo 10 caracteres)
     */
    public void setCodigoBcrp(String codigoBcrp) {
        this.codigoBcrp = codigoBcrp;
    }

    /**
     * Devuelve la razón social de la entidad.
     *
     * @return la razón social de la entidad
     */
    public String getRazonSocial() {
        return razonSocial;
    }

    /**
     * Establece la razón social de la entidad.
     *
     * @param razonSocial la razón social de la entidad
     */
    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    /**
     * Devuelve el nombre comercial de la entidad.
     *
     * @return el nombre comercial de la entidad
     */
    public String getNombreComercial() {
        return nombreComercial;
    }

    /**
     * Establece el nombre comercial de la entidad.
     *
     * @param nombreComercial el nombre comercial de la entidad
     */
    public void setNombreComercial(String nombreComercial) {
        this.nombreComercial = nombreComercial;
    }

    /**
     * Devuelve el canal interoperable por el que opera la entidad.
     *
     * @return el canal interoperable por el que opera la entidad
     */
    public String getCanalInteroperable() {
        return canalInteroperable;
    }

    /**
     * Establece el canal interoperable por el que opera la entidad.
     *
     * @param canalInteroperable el canal interoperable por el que opera la entidad
     */
    public void setCanalInteroperable(String canalInteroperable) {
        this.canalInteroperable = canalInteroperable;
    }

    /**
     * Devuelve la URL del endpoint de healthcheck usado para el monitoreo (opcional).
     *
     * @return la URL del endpoint de healthcheck usado para el monitoreo (opcional)
     */
    public String getUrlHealthcheck() {
        return urlHealthcheck;
    }

    /**
     * Establece la URL del endpoint de healthcheck usado para el monitoreo (opcional).
     *
     * @param urlHealthcheck la URL del endpoint de healthcheck usado para el monitoreo (opcional)
     */
    public void setUrlHealthcheck(String urlHealthcheck) {
        this.urlHealthcheck = urlHealthcheck;
    }

    /**
     * Devuelve la frecuencia de monitoreo en segundos.
     *
     * @return la frecuencia de monitoreo en segundos
     */
    public Integer getFrecuenciaMonitoreoSeg() {
        return frecuenciaMonitoreoSeg;
    }

    /**
     * Establece la frecuencia de monitoreo en segundos.
     *
     * @param frecuenciaMonitoreoSeg la frecuencia de monitoreo en segundos
     */
    public void setFrecuenciaMonitoreoSeg(Integer frecuenciaMonitoreoSeg) {
        this.frecuenciaMonitoreoSeg = frecuenciaMonitoreoSeg;
    }

    /**
     * Devuelve el indicador de si la entidad está activa.
     *
     * @return el indicador de si la entidad está activa
     */
    public Boolean getActivo() {
        return activo;
    }

    /**
     * Establece el indicador de si la entidad está activa.
     *
     * @param activo el indicador de si la entidad está activa
     */
    public void setActivo(Boolean activo) {
        this.activo = activo;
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
     * Builder fluido para construir instancias de {@link EntidadFinanciera}.
     */
    public static class EntidadFinancieraBuilder {
        private Long idEntidad;
        private String codigoBcrp;
        private String razonSocial;
        private String nombreComercial;
        private String canalInteroperable;
        private String urlHealthcheck;
        private Integer frecuenciaMonitoreoSeg = 30;
        private Boolean activo = true;
        private LocalDateTime fechaCreacion;

        /**
         * Constructor de acceso restringido al paquete; se obtiene mediante {@link EntidadFinanciera#builder()}.
         */
        EntidadFinancieraBuilder() {
        }

        /**
         * Define el identificador único de la entidad (clave primaria autogenerada) en el builder.
         *
         * @param idEntidad el identificador único de la entidad (clave primaria autogenerada)
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder idEntidad(Long idEntidad) {
            this.idEntidad = idEntidad;
            return this;
        }

        /**
         * Define el código BCRP único de la entidad (máximo 10 caracteres) en el builder.
         *
         * @param codigoBcrp el código BCRP único de la entidad (máximo 10 caracteres)
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder codigoBcrp(String codigoBcrp) {
            this.codigoBcrp = codigoBcrp;
            return this;
        }

        /**
         * Define la razón social de la entidad en el builder.
         *
         * @param razonSocial la razón social de la entidad
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder razonSocial(String razonSocial) {
            this.razonSocial = razonSocial;
            return this;
        }

        /**
         * Define el nombre comercial de la entidad en el builder.
         *
         * @param nombreComercial el nombre comercial de la entidad
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder nombreComercial(String nombreComercial) {
            this.nombreComercial = nombreComercial;
            return this;
        }

        /**
         * Define el canal interoperable por el que opera la entidad en el builder.
         *
         * @param canalInteroperable el canal interoperable por el que opera la entidad
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder canalInteroperable(String canalInteroperable) {
            this.canalInteroperable = canalInteroperable;
            return this;
        }

        /**
         * Define la URL del endpoint de healthcheck usado para el monitoreo (opcional) en el builder.
         *
         * @param urlHealthcheck la URL del endpoint de healthcheck usado para el monitoreo (opcional)
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder urlHealthcheck(String urlHealthcheck) {
            this.urlHealthcheck = urlHealthcheck;
            return this;
        }

        /**
         * Define la frecuencia de monitoreo en segundos en el builder.
         *
         * @param frecuenciaMonitoreoSeg la frecuencia de monitoreo en segundos
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder frecuenciaMonitoreoSeg(Integer frecuenciaMonitoreoSeg) {
            this.frecuenciaMonitoreoSeg = frecuenciaMonitoreoSeg;
            return this;
        }

        /**
         * Define el indicador de si la entidad está activa en el builder.
         *
         * @param activo el indicador de si la entidad está activa
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder activo(Boolean activo) {
            this.activo = activo;
            return this;
        }

        /**
         * Define la fecha y hora de creación del registro en el builder.
         *
         * @param fechaCreacion la fecha y hora de creación del registro
         * @return el propio builder, para encadenar llamadas
         */
        public EntidadFinancieraBuilder fechaCreacion(LocalDateTime fechaCreacion) {
            this.fechaCreacion = fechaCreacion;
            return this;
        }

        /**
         * Construye la {@link EntidadFinanciera} con los valores acumulados en el builder.
         *
         * @return una nueva instancia de {@link EntidadFinanciera}
         */
        public EntidadFinanciera build() {
            return new EntidadFinanciera(idEntidad, codigoBcrp, razonSocial, nombreComercial,
                    canalInteroperable, urlHealthcheck, frecuenciaMonitoreoSeg, activo, fechaCreacion);
        }
    }
}
