package pe.gob.bcrp.sigir.web.dto;

/**
 * DTO de salida con el estado de salud (semáforo de telemetría) de una entidad financiera.
 *
 * <p>Es devuelto por {@code GET /api/v1/entidades/salud} para el monitoreo en tiempo real del ecosistema
 * de pagos del Switch CCE.</p>
 */
public class EntidadSaludDTO {
    /**
     * Identificador interno de la entidad.
     */
    private Long idEntidad;
    /**
     * Código BCRP de la entidad.
     */
    private String codigoBcrp;
    /**
     * Nombre comercial de la entidad.
     */
    private String nombreComercial;
    /**
     * Canal interoperable de la entidad.
     */
    private String canalInteroperable;
    /**
     * Estado de salud; según el comentario del código, uno de {@code SALUDABLE}, {@code DEGRADADO} o {@code CAIDO}.
     */
    private String estadoSalud;      // 'SALUDABLE', 'DEGRADADO', 'CAIDO'
    /**
     * Latencia observada, en milisegundos.
     */
    private Integer latenciaMs;
    /**
     * Cantidad de incidentes activos de la entidad.
     */
    private Integer incidentesActivos;
    /**
     * Marca de tiempo del último sondeo, expresada como texto.
     */
    private String ultimoSondeo;

    /**
     * Construye un {@code EntidadSaludDTO} vacío (requerido por Jackson y el binding de Spring).
     */
    public EntidadSaludDTO() {
    }

    /**
     * Construye un {@code EntidadSaludDTO} con todos sus campos.
     *
     * @param idEntidad el identificador interno de la entidad
     * @param codigoBcrp el código BCRP de la entidad
     * @param nombreComercial el nombre comercial de la entidad
     * @param canalInteroperable el canal interoperable de la entidad
     * @param estadoSalud el estado de salud de la entidad
     * @param latenciaMs la latencia observada, en milisegundos
     * @param incidentesActivos la cantidad de incidentes activos de la entidad
     * @param ultimoSondeo la marca de tiempo del último sondeo, en texto
     */
    public EntidadSaludDTO(Long idEntidad, String codigoBcrp, String nombreComercial, String canalInteroperable,
                           String estadoSalud, Integer latenciaMs, Integer incidentesActivos, String ultimoSondeo) {
        this.idEntidad = idEntidad;
        this.codigoBcrp = codigoBcrp;
        this.nombreComercial = nombreComercial;
        this.canalInteroperable = canalInteroperable;
        this.estadoSalud = estadoSalud;
        this.latenciaMs = latenciaMs;
        this.incidentesActivos = incidentesActivos;
        this.ultimoSondeo = ultimoSondeo;
    }

    /**
     * Crea un nuevo constructor fluido (builder) de este DTO.
     *
     * @return un {@link EntidadSaludDTOBuilder} nuevo
     */
    public static EntidadSaludDTOBuilder builder() {
        return new EntidadSaludDTOBuilder();
    }

    /**
     * Obtiene el identificador interno de la entidad.
     *
     * @return el identificador interno de la entidad
     */
    public Long getIdEntidad() {
        return idEntidad;
    }

    /**
     * Establece el identificador interno de la entidad.
     *
     * @param idEntidad el identificador interno de la entidad
     */
    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }

    /**
     * Obtiene el código BCRP de la entidad.
     *
     * @return el código BCRP de la entidad
     */
    public String getCodigoBcrp() {
        return codigoBcrp;
    }

    /**
     * Establece el código BCRP de la entidad.
     *
     * @param codigoBcrp el código BCRP de la entidad
     */
    public void setCodigoBcrp(String codigoBcrp) {
        this.codigoBcrp = codigoBcrp;
    }

    /**
     * Obtiene el nombre comercial de la entidad.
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
     * Obtiene el canal interoperable de la entidad.
     *
     * @return el canal interoperable de la entidad
     */
    public String getCanalInteroperable() {
        return canalInteroperable;
    }

    /**
     * Establece el canal interoperable de la entidad.
     *
     * @param canalInteroperable el canal interoperable de la entidad
     */
    public void setCanalInteroperable(String canalInteroperable) {
        this.canalInteroperable = canalInteroperable;
    }

    /**
     * Obtiene el estado de salud de la entidad.
     *
     * @return el estado de salud de la entidad
     */
    public String getEstadoSalud() {
        return estadoSalud;
    }

    /**
     * Establece el estado de salud de la entidad.
     *
     * @param estadoSalud el estado de salud de la entidad
     */
    public void setEstadoSalud(String estadoSalud) {
        this.estadoSalud = estadoSalud;
    }

    /**
     * Obtiene la latencia observada, en milisegundos.
     *
     * @return la latencia observada, en milisegundos
     */
    public Integer getLatenciaMs() {
        return latenciaMs;
    }

    /**
     * Establece la latencia observada, en milisegundos.
     *
     * @param latenciaMs la latencia observada, en milisegundos
     */
    public void setLatenciaMs(Integer latenciaMs) {
        this.latenciaMs = latenciaMs;
    }

    /**
     * Obtiene la cantidad de incidentes activos de la entidad.
     *
     * @return la cantidad de incidentes activos de la entidad
     */
    public Integer getIncidentesActivos() {
        return incidentesActivos;
    }

    /**
     * Establece la cantidad de incidentes activos de la entidad.
     *
     * @param incidentesActivos la cantidad de incidentes activos de la entidad
     */
    public void setIncidentesActivos(Integer incidentesActivos) {
        this.incidentesActivos = incidentesActivos;
    }

    /**
     * Obtiene la marca de tiempo del último sondeo, en texto.
     *
     * @return la marca de tiempo del último sondeo, en texto
     */
    public String getUltimoSondeo() {
        return ultimoSondeo;
    }

    /**
     * Establece la marca de tiempo del último sondeo, en texto.
     *
     * @param ultimoSondeo la marca de tiempo del último sondeo, en texto
     */
    public void setUltimoSondeo(String ultimoSondeo) {
        this.ultimoSondeo = ultimoSondeo;
    }

    /**
     * Builder fluido para {@link EntidadSaludDTO}.
     */
    public static class EntidadSaludDTOBuilder {
        private Long idEntidad;
        private String codigoBcrp;
        private String nombreComercial;
        private String canalInteroperable;
        private String estadoSalud;
        private Integer latenciaMs;
        private Integer incidentesActivos;
        private String ultimoSondeo;

        EntidadSaludDTOBuilder() {
        }

        /**
         * Establece el identificador interno de la entidad.
         *
         * @param idEntidad el identificador interno de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder idEntidad(Long idEntidad) {
            this.idEntidad = idEntidad;
            return this;
        }

        /**
         * Establece el código BCRP de la entidad.
         *
         * @param codigoBcrp el código BCRP de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder codigoBcrp(String codigoBcrp) {
            this.codigoBcrp = codigoBcrp;
            return this;
        }

        /**
         * Establece el nombre comercial de la entidad.
         *
         * @param nombreComercial el nombre comercial de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder nombreComercial(String nombreComercial) {
            this.nombreComercial = nombreComercial;
            return this;
        }

        /**
         * Establece el canal interoperable de la entidad.
         *
         * @param canalInteroperable el canal interoperable de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder canalInteroperable(String canalInteroperable) {
            this.canalInteroperable = canalInteroperable;
            return this;
        }

        /**
         * Establece el estado de salud de la entidad.
         *
         * @param estadoSalud el estado de salud de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder estadoSalud(String estadoSalud) {
            this.estadoSalud = estadoSalud;
            return this;
        }

        /**
         * Establece la latencia observada, en milisegundos.
         *
         * @param latenciaMs la latencia observada, en milisegundos
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder latenciaMs(Integer latenciaMs) {
            this.latenciaMs = latenciaMs;
            return this;
        }

        /**
         * Establece la cantidad de incidentes activos de la entidad.
         *
         * @param incidentesActivos la cantidad de incidentes activos de la entidad
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder incidentesActivos(Integer incidentesActivos) {
            this.incidentesActivos = incidentesActivos;
            return this;
        }

        /**
         * Establece la marca de tiempo del último sondeo, en texto.
         *
         * @param ultimoSondeo la marca de tiempo del último sondeo, en texto
         * @return este mismo builder, para encadenar llamadas
         */
        public EntidadSaludDTOBuilder ultimoSondeo(String ultimoSondeo) {
            this.ultimoSondeo = ultimoSondeo;
            return this;
        }

        /**
         * Construye la instancia con los valores acumulados en el builder.
         *
         * @return un nuevo {@link EntidadSaludDTO}
         */
        public EntidadSaludDTO build() {
            return new EntidadSaludDTO(idEntidad, codigoBcrp, nombreComercial, canalInteroperable,
                    estadoSalud, latenciaMs, incidentesActivos, ultimoSondeo);
        }
    }
}
