package pe.gob.bcrp.sigir.web.dto;

/**
 * DTO de salida con las métricas de indisponibilidad de una entidad financiera (RF-09).
 *
 * <p>Cada elemento de la respuesta de {@code GET /api/v1/reportes/indisponibilidad}; también se anida en
 * {@link KpiDashboardDTO#getPorEntidad()}. Incluye MTTR (tiempo medio de resolución), MTTD (tiempo medio de
 * detección) y porcentaje de disponibilidad (uptime).</p>
 */
public class IndisponibilidadDTO {
    /**
     * Identificador de la entidad.
     */
    private Long idEntidad;
    /**
     * Código BCRP de la entidad.
     */
    private String codigoBcrp;
    /**
     * Nombre de la entidad.
     */
    private String nombreEntidad;
    /**
     * Total de incidentes de la entidad en el periodo.
     */
    private long totalIncidentes;
    /**
     * Cantidad de incidentes críticos.
     */
    private long incidentesCriticos;
    /**
     * MTTR (tiempo medio de resolución), en minutos.
     */
    private Double mttrMinutos;
    /**
     * MTTD (tiempo medio de detección), en minutos.
     */
    private Double mttdMinutos;
    /**
     * Total de minutos de indisponibilidad.
     */
    private long minutosIndisponibles;
    /**
     * Porcentaje de disponibilidad (uptime).
     */
    private Double uptimePct;

    /**
     * Construye un {@code IndisponibilidadDTO} vacío (requerido por Jackson y el binding de Spring).
     */
    public IndisponibilidadDTO() {}

    /**
     * Obtiene el identificador de la entidad.
     *
     * @return el identificador de la entidad
     */
    public Long getIdEntidad() { return idEntidad; }
    /**
     * Establece el identificador de la entidad.
     *
     * @param v el identificador de la entidad
     */
    public void setIdEntidad(Long v) { this.idEntidad = v; }
    /**
     * Obtiene el código BCRP de la entidad.
     *
     * @return el código BCRP de la entidad
     */
    public String getCodigoBcrp() { return codigoBcrp; }
    /**
     * Establece el código BCRP de la entidad.
     *
     * @param v el código BCRP de la entidad
     */
    public void setCodigoBcrp(String v) { this.codigoBcrp = v; }
    /**
     * Obtiene el nombre de la entidad.
     *
     * @return el nombre de la entidad
     */
    public String getNombreEntidad() { return nombreEntidad; }
    /**
     * Establece el nombre de la entidad.
     *
     * @param v el nombre de la entidad
     */
    public void setNombreEntidad(String v) { this.nombreEntidad = v; }
    /**
     * Obtiene el total de incidentes de la entidad en el periodo.
     *
     * @return el total de incidentes de la entidad en el periodo
     */
    public long getTotalIncidentes() { return totalIncidentes; }
    /**
     * Establece el total de incidentes de la entidad en el periodo.
     *
     * @param v el total de incidentes de la entidad en el periodo
     */
    public void setTotalIncidentes(long v) { this.totalIncidentes = v; }
    /**
     * Obtiene la cantidad de incidentes críticos de la entidad.
     *
     * @return la cantidad de incidentes críticos de la entidad
     */
    public long getIncidentesCriticos() { return incidentesCriticos; }
    /**
     * Establece la cantidad de incidentes críticos de la entidad.
     *
     * @param v la cantidad de incidentes críticos de la entidad
     */
    public void setIncidentesCriticos(long v) { this.incidentesCriticos = v; }
    /**
     * Obtiene el MTTR (tiempo medio de resolución) en minutos.
     *
     * @return el MTTR (tiempo medio de resolución) en minutos
     */
    public Double getMttrMinutos() { return mttrMinutos; }
    /**
     * Establece el MTTR (tiempo medio de resolución) en minutos.
     *
     * @param v el MTTR (tiempo medio de resolución) en minutos
     */
    public void setMttrMinutos(Double v) { this.mttrMinutos = v; }
    /**
     * Obtiene el MTTD (tiempo medio de detección) en minutos.
     *
     * @return el MTTD (tiempo medio de detección) en minutos
     */
    public Double getMttdMinutos() { return mttdMinutos; }
    /**
     * Establece el MTTD (tiempo medio de detección) en minutos.
     *
     * @param v el MTTD (tiempo medio de detección) en minutos
     */
    public void setMttdMinutos(Double v) { this.mttdMinutos = v; }
    /**
     * Obtiene el total de minutos de indisponibilidad.
     *
     * @return el total de minutos de indisponibilidad
     */
    public long getMinutosIndisponibles() { return minutosIndisponibles; }
    /**
     * Establece el total de minutos de indisponibilidad.
     *
     * @param v el total de minutos de indisponibilidad
     */
    public void setMinutosIndisponibles(long v) { this.minutosIndisponibles = v; }
    /**
     * Obtiene el porcentaje de disponibilidad (uptime).
     *
     * @return el porcentaje de disponibilidad (uptime)
     */
    public Double getUptimePct() { return uptimePct; }
    /**
     * Establece el porcentaje de disponibilidad (uptime).
     *
     * @param v el porcentaje de disponibilidad (uptime)
     */
    public void setUptimePct(Double v) { this.uptimePct = v; }
}
