package pe.gob.bcrp.sigir.web.dto;

import java.util.List;

/**
 * DTO de salida del dashboard global de KPIs (RF-09).
 *
 * <p>Respuesta de {@code GET /api/v1/reportes/kpis}: totales de incidentes, MTTR/MTTD globales, uptime global
 * y el detalle por entidad.</p>
 */
public class KpiDashboardDTO {
    /**
     * Total de incidentes del periodo.
     */
    private long totalIncidentes;
    /**
     * Cantidad de incidentes activos.
     */
    private long activos;
    /**
     * Cantidad de incidentes cerrados.
     */
    private long cerrados;
    /**
     * MTTR global (tiempo medio de resolución), en minutos.
     */
    private Double mttrGlobalMinutos;
    /**
     * MTTD global (tiempo medio de detección), en minutos.
     */
    private Double mttdGlobalMinutos;
    /**
     * Porcentaje de disponibilidad (uptime) global.
     */
    private Double uptimeGlobalPct;
    /**
     * Detalle de indisponibilidad por entidad.
     */
    private List<IndisponibilidadDTO> porEntidad;

    /**
     * Obtiene el total de incidentes del periodo.
     *
     * @return el total de incidentes del periodo
     */
    public long getTotalIncidentes() { return totalIncidentes; }
    /**
     * Establece el total de incidentes del periodo.
     *
     * @param v el total de incidentes del periodo
     */
    public void setTotalIncidentes(long v) { this.totalIncidentes = v; }
    /**
     * Obtiene la cantidad de incidentes activos.
     *
     * @return la cantidad de incidentes activos
     */
    public long getActivos() { return activos; }
    /**
     * Establece la cantidad de incidentes activos.
     *
     * @param v la cantidad de incidentes activos
     */
    public void setActivos(long v) { this.activos = v; }
    /**
     * Obtiene la cantidad de incidentes cerrados.
     *
     * @return la cantidad de incidentes cerrados
     */
    public long getCerrados() { return cerrados; }
    /**
     * Establece la cantidad de incidentes cerrados.
     *
     * @param v la cantidad de incidentes cerrados
     */
    public void setCerrados(long v) { this.cerrados = v; }
    /**
     * Obtiene el MTTR global en minutos.
     *
     * @return el MTTR global en minutos
     */
    public Double getMttrGlobalMinutos() { return mttrGlobalMinutos; }
    /**
     * Establece el MTTR global en minutos.
     *
     * @param v el MTTR global en minutos
     */
    public void setMttrGlobalMinutos(Double v) { this.mttrGlobalMinutos = v; }
    /**
     * Obtiene el MTTD global en minutos.
     *
     * @return el MTTD global en minutos
     */
    public Double getMttdGlobalMinutos() { return mttdGlobalMinutos; }
    /**
     * Establece el MTTD global en minutos.
     *
     * @param v el MTTD global en minutos
     */
    public void setMttdGlobalMinutos(Double v) { this.mttdGlobalMinutos = v; }
    /**
     * Obtiene el porcentaje de disponibilidad (uptime) global.
     *
     * @return el porcentaje de disponibilidad (uptime) global
     */
    public Double getUptimeGlobalPct() { return uptimeGlobalPct; }
    /**
     * Establece el porcentaje de disponibilidad (uptime) global.
     *
     * @param v el porcentaje de disponibilidad (uptime) global
     */
    public void setUptimeGlobalPct(Double v) { this.uptimeGlobalPct = v; }
    /**
     * Obtiene el detalle de indisponibilidad por entidad.
     *
     * @return el detalle de indisponibilidad por entidad
     */
    public List<IndisponibilidadDTO> getPorEntidad() { return porEntidad; }
    /**
     * Establece el detalle de indisponibilidad por entidad.
     *
     * @param v el detalle de indisponibilidad por entidad
     */
    public void setPorEntidad(List<IndisponibilidadDTO> v) { this.porEntidad = v; }
}
