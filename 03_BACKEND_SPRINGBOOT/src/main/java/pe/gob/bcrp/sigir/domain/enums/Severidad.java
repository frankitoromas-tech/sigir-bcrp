package pe.gob.bcrp.sigir.domain.enums;

/**
 * Grado de severidad e impacto del incidente sobre el sistema nacional de pagos.
 */
public enum Severidad {
    /**
     * Severidad baja (nivel 1): impacto cosmético o latencia leve, sin afectación a saldos.
     */
    BAJA(1, "Impacto cosmético o latencia leve sin afectación a saldos"),
    /**
     * Severidad media (nivel 2): degradación parcial de servicios con canal alternativo.
     */
    MEDIA(2, "Degradación parcial de servicios con canal alternativo"),
    /**
     * Severidad alta (nivel 3): caída de servicio o afectación transaccional considerable.
     */
    ALTA(3, "Caída de servicio o afectación transaccional considerable"),
    /**
     * Severidad crítica (nivel 4): interrupción total del switch o brecha de seguridad con pérdida de datos.
     */
    CRITICA(4, "Interrupción total de switch o brecha de seguridad con pérdida de datos");

    private final int nivel;
    private final String detalle;

    /**
     * Constructor del enum.
     *
     * @param nivel nivel numérico de severidad (mayor valor indica mayor gravedad)
     * @param detalle descripción del impacto asociado a la severidad
     */
    Severidad(int nivel, String detalle) {
        this.nivel = nivel;
        this.detalle = detalle;
    }

    /**
     * Devuelve el nivel numérico de la severidad.
     *
     * @return nivel de severidad (1 a 4)
     */
    public int getNivel() {
        return nivel;
    }

    /**
     * Devuelve la descripción del impacto asociado a la severidad.
     *
     * @return detalle del impacto
     */
    public String getDetalle() {
        return detalle;
    }
}
