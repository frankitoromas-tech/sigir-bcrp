package pe.gob.bcrp.sigir.domain.enums;

/**
 * Canal u origen mediante el cual se identificó y capturó el incidente.
 */
public enum OrigenDeteccion {
    /**
     * Incidente capturado por el worker de telemetría y sondeo de salud.
     */
    AUTOMATICO("Capturado por el worker de telemetría y sondeo de salud"),
    /**
     * Incidente ingresado formalmente por personal autorizado de la entidad o del BCRP.
     */
    MANUAL_OPERADOR("Ingresado formalmente por personal autorizado de la entidad o BCRP");

    private final String descripcion;

    /**
     * Constructor del enum.
     *
     * @param descripcion descripción funcional del origen
     */
    OrigenDeteccion(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Devuelve la descripción funcional del origen de detección.
     *
     * @return descripción del origen
     */
    public String getDescripcion() {
        return descripcion;
    }
}
