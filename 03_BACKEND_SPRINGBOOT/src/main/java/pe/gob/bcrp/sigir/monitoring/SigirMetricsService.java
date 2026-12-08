package pe.gob.bcrp.sigir.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Servicio centralizado de métricas de negocio y rendimiento (Micrometer / Prometheus)
 * alineado a los indicadores regulatorios de la Circular BCRP N° 0014-2023.
 */
@Service
public class SigirMetricsService {

    private final Counter incidentesManualesCounter;
    private final Counter incidentesAutomaticosCounter;
    private final Counter reportesSftCompiladosCounter;
    private final Timer telemetriaSondeoTimer;
    private final AtomicInteger incidentesActivosGaugeValue = new AtomicInteger(0);
    private final AtomicReference<Double> slaDisponibilidadGaugeValue = new AtomicReference<>(99.98);

    /**
     * Registra en el {@link MeterRegistry} los contadores, el temporizador y los gauges del sistema:
     * {@code sigir.incidentes.creados} (con etiqueta {@code origen}), {@code sigir.reportes.sft.compilados},
     * {@code sigir.telemetria.sondeo.duracion} (percentiles 0.5, 0.95 y 0.99),
     * {@code sigir.incidentes.activos} y {@code sigir.sla.disponibilidad}.
     *
     * @param meterRegistry registro de métricas de Micrometer
     */
    public SigirMetricsService(MeterRegistry meterRegistry) {
        this.incidentesManualesCounter = Counter.builder("sigir.incidentes.creados")
                .description("Total de incidentes registrados manualmente en consola NOC")
                .tag("origen", "MANUAL_OPERADOR")
                .register(meterRegistry);

        this.incidentesAutomaticosCounter = Counter.builder("sigir.incidentes.creados")
                .description("Total de incidentes detectados automáticamente por telemetría")
                .tag("origen", "AUTOMATICO")
                .register(meterRegistry);

        this.reportesSftCompiladosCounter = Counter.builder("sigir.reportes.sft.compilados")
                .description("Total de archivos regulatorios SFT BCRP compilados con sello SHA-256")
                .register(meterRegistry);

        this.telemetriaSondeoTimer = Timer.builder("sigir.telemetria.sondeo.duracion")
                .description("Latencia de respuesta de pasarelas interoperables durante el sondeo CCE")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);

        Gauge.builder("sigir.incidentes.activos", incidentesActivosGaugeValue, AtomicInteger::get)
                .description("Cantidad actual de incidentes abiertos pendientes de cierre")
                .register(meterRegistry);

        Gauge.builder("sigir.sla.disponibilidad", slaDisponibilidadGaugeValue, AtomicReference::get)
                .description("Disponibilidad operativa global calculada frente al umbral BCRP 99.90%")
                .baseUnit("percent")
                .register(meterRegistry);
    }

    /**
     * Incrementa el contador de incidentes creados manualmente.
     */
    public void registrarIncidenteManual() {
        incidentesManualesCounter.increment();
    }

    /**
     * Incrementa el contador de incidentes detectados automáticamente.
     */
    public void registrarIncidenteAutomatico() {
        incidentesAutomaticosCounter.increment();
    }

    /**
     * Incrementa el contador de reportes SFT compilados.
     */
    public void registrarReporteSftCompilado() {
        reportesSftCompiladosCounter.increment();
    }

    /**
     * Registra la duración de un sondeo de salud en el temporizador. Los valores negativos se
     * registran como 0.
     *
     * @param duracionMs duración del sondeo en milisegundos
     */
    public void registrarDuracionSondeoMs(long duracionMs) {
        telemetriaSondeoTimer.record(Math.max(0L, duracionMs), TimeUnit.MILLISECONDS);
    }

    /**
     * Actualiza los valores de los gauges de incidentes activos y de disponibilidad (SLA). La cantidad
     * de activos negativa se registra como 0.
     *
     * @param activosCount  cantidad de incidentes abiertos
     * @param slaPorcentaje disponibilidad estimada en porcentaje
     */
    public void actualizarEstadoOperativo(int activosCount, double slaPorcentaje) {
        incidentesActivosGaugeValue.set(Math.max(0, activosCount));
        slaDisponibilidadGaugeValue.set(slaPorcentaje);
    }

    /**
     * Devuelve la última disponibilidad (SLA) registrada en el gauge.
     *
     * @return disponibilidad en porcentaje
     */
    public double getSlaActual() {
        return slaDisponibilidadGaugeValue.get();
    }

    /**
     * Devuelve la última cantidad de incidentes activos registrada en el gauge.
     *
     * @return cantidad de incidentes activos
     */
    public int getIncidentesActivosGauge() {
        return incidentesActivosGaugeValue.get();
    }
}
