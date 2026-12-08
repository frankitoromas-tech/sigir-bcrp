package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.*;

/**
 * Entidad JPA que representa una categoría normativa de incidente, tal como la define la
 * Circular BCRP N.° 0014-2023 para el Switch CCE.
 * <p>Se persiste en la tabla {@code categorias_incidentes}. Cada categoría se identifica por un
 * código normativo único y puede estar marcada como detectable de forma automática por el
 * worker de telemetría. Es referenciada por {@link Incidente}.</p>
 */
@Entity
@Table(name = "categorias_incidentes")
public class CategoriaIncidente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Long idCategoria;

    @Column(name = "codigo_normativo", nullable = false, unique = true, length = 20)
    private String codigoNormativo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "es_deteccion_automatica", nullable = false)
    private Boolean esDeteccionAutomatica = false;

    /**
     * Constructor sin argumentos requerido por JPA.
     */
    public CategoriaIncidente() {
    }

    /**
     * Constructor completo. Si {@code esDeteccionAutomatica} es {@code null} se asume {@code false}.
     *
     * @param idCategoria identificador de la categoría
     * @param codigoNormativo código normativo único
     * @param nombre nombre de la categoría
     * @param descripcion descripción de la categoría
     * @param esDeteccionAutomatica indica si se detecta automáticamente; {@code null} equivale a {@code false}
     */
    public CategoriaIncidente(Long idCategoria, String codigoNormativo, String nombre, String descripcion, Boolean esDeteccionAutomatica) {
        this.idCategoria = idCategoria;
        this.codigoNormativo = codigoNormativo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.esDeteccionAutomatica = esDeteccionAutomatica != null ? esDeteccionAutomatica : false;
    }

    /**
     * Crea un nuevo builder para construir instancias de {@link CategoriaIncidente}.
     *
     * @return un builder con los valores por defecto de la entidad
     */
    public static CategoriaIncidenteBuilder builder() {
        return new CategoriaIncidenteBuilder();
    }

    /**
     * Devuelve el identificador único de la categoría (clave primaria autogenerada).
     *
     * @return el identificador único de la categoría (clave primaria autogenerada)
     */
    public Long getIdCategoria() {
        return idCategoria;
    }

    /**
     * Establece el identificador único de la categoría (clave primaria autogenerada).
     *
     * @param idCategoria el identificador único de la categoría (clave primaria autogenerada)
     */
    public void setIdCategoria(Long idCategoria) {
        this.idCategoria = idCategoria;
    }

    /**
     * Devuelve el código normativo único de la categoría (máximo 20 caracteres).
     *
     * @return el código normativo único de la categoría (máximo 20 caracteres)
     */
    public String getCodigoNormativo() {
        return codigoNormativo;
    }

    /**
     * Establece el código normativo único de la categoría (máximo 20 caracteres).
     *
     * @param codigoNormativo el código normativo único de la categoría (máximo 20 caracteres)
     */
    public void setCodigoNormativo(String codigoNormativo) {
        this.codigoNormativo = codigoNormativo;
    }

    /**
     * Devuelve el nombre de la categoría (máximo 100 caracteres).
     *
     * @return el nombre de la categoría (máximo 100 caracteres)
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Establece el nombre de la categoría (máximo 100 caracteres).
     *
     * @param nombre el nombre de la categoría (máximo 100 caracteres)
     */
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    /**
     * Devuelve la descripción de la categoría.
     *
     * @return la descripción de la categoría
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Establece la descripción de la categoría.
     *
     * @param descripcion la descripción de la categoría
     */
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Devuelve el indicador de si la categoría puede detectarse automáticamente.
     *
     * @return el indicador de si la categoría puede detectarse automáticamente
     */
    public Boolean getEsDeteccionAutomatica() {
        return esDeteccionAutomatica;
    }

    /**
     * Establece el indicador de si la categoría puede detectarse automáticamente.
     *
     * @param esDeteccionAutomatica el indicador de si la categoría puede detectarse automáticamente
     */
    public void setEsDeteccionAutomatica(Boolean esDeteccionAutomatica) {
        this.esDeteccionAutomatica = esDeteccionAutomatica;
    }

    /**
     * Builder fluido para construir instancias de {@link CategoriaIncidente}.
     */
    public static class CategoriaIncidenteBuilder {
        private Long idCategoria;
        private String codigoNormativo;
        private String nombre;
        private String descripcion;
        private Boolean esDeteccionAutomatica = false;

        /**
         * Constructor de acceso restringido al paquete; se obtiene mediante {@link CategoriaIncidente#builder()}.
         */
        CategoriaIncidenteBuilder() {
        }

        /**
         * Define el identificador único de la categoría (clave primaria autogenerada) en el builder.
         *
         * @param idCategoria el identificador único de la categoría (clave primaria autogenerada)
         * @return el propio builder, para encadenar llamadas
         */
        public CategoriaIncidenteBuilder idCategoria(Long idCategoria) {
            this.idCategoria = idCategoria;
            return this;
        }

        /**
         * Define el código normativo único de la categoría (máximo 20 caracteres) en el builder.
         *
         * @param codigoNormativo el código normativo único de la categoría (máximo 20 caracteres)
         * @return el propio builder, para encadenar llamadas
         */
        public CategoriaIncidenteBuilder codigoNormativo(String codigoNormativo) {
            this.codigoNormativo = codigoNormativo;
            return this;
        }

        /**
         * Define el nombre de la categoría (máximo 100 caracteres) en el builder.
         *
         * @param nombre el nombre de la categoría (máximo 100 caracteres)
         * @return el propio builder, para encadenar llamadas
         */
        public CategoriaIncidenteBuilder nombre(String nombre) {
            this.nombre = nombre;
            return this;
        }

        /**
         * Define la descripción de la categoría en el builder.
         *
         * @param descripcion la descripción de la categoría
         * @return el propio builder, para encadenar llamadas
         */
        public CategoriaIncidenteBuilder descripcion(String descripcion) {
            this.descripcion = descripcion;
            return this;
        }

        /**
         * Define el indicador de si la categoría puede detectarse automáticamente en el builder.
         *
         * @param esDeteccionAutomatica el indicador de si la categoría puede detectarse automáticamente
         * @return el propio builder, para encadenar llamadas
         */
        public CategoriaIncidenteBuilder esDeteccionAutomatica(Boolean esDeteccionAutomatica) {
            this.esDeteccionAutomatica = esDeteccionAutomatica;
            return this;
        }

        /**
         * Construye la {@link CategoriaIncidente} con los valores acumulados en el builder.
         *
         * @return una nueva instancia de {@link CategoriaIncidente}
         */
        public CategoriaIncidente build() {
            return new CategoriaIncidente(idCategoria, codigoNormativo, nombre, descripcion, esDeteccionAutomatica);
        }
    }
}
