package pe.gob.bcrp.sigir.domain.enums;

/**
 * Representa los estados finitos del ciclo de vida de un incidente regulatorio
 * según la máquina de estados aprobada en la normativa BCRP.
 */
public enum EstadoIncidente {
    /**
     * Incidente recién ingresado por una sonda o por la mesa de ayuda (estado inicial).
     */
    REGISTRADO("Incidente ingresado por sonda o mesa de ayuda"),
    /**
     * Incidente asignado a un equipo técnico para su diagnóstico preliminar.
     */
    EN_EVALUACION("Asignado a equipo técnico para diagnóstico preliminar"),
    /**
     * Protocolos de contingencia y failover en ejecución.
     */
    EN_MITIGACION("Protocolos de contingencia y failover en ejecución"),
    /**
     * Servicio técnico y flujo transaccional restablecidos.
     */
    RESUELTO("Servicio técnico y flujo transaccional restablecido"),
    /**
     * Liquidación verificada y cierre formal; el incidente queda listo para el reporte SFT.
     */
    CERRADO("Verificación de liquidación y cierre formal para reporte SFT");

    private final String descripcion;

    /**
     * Constructor del enum.
     *
     * @param descripcion descripción funcional del estado
     */
    EstadoIncidente(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Devuelve la descripción funcional del estado.
     *
     * @return descripción del estado
     */
    public String getDescripcion() {
        return descripcion;
    }
}
