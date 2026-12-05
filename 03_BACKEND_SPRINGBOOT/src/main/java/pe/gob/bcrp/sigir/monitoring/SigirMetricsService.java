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

    public void registrarIncidenteManual() {
        incidentesManualesCounter.increment();
    }

    public void registrarIncidenteAutomatico() {
        incidentesAutomaticosCounter.increment();
    }

    public void registrarReporteSftCompilado() {
        reportesSftCompiladosCounter.increment();
    }

    public void registrarDuracionSondeoMs(long duracionMs) {
        telemetriaSondeoTimer.record(Math.max(0L, duracionMs), TimeUnit.MILLISECONDS);
    }

    public void actualizarEstadoOperativo(int activosCount, double slaPorcentaje) {
        incidentesActivosGaugeValue.set(Math.max(0, activosCount));
        slaDisponibilidadGaugeValue.set(slaPorcentaje);
    }

    public double getSlaActual() {
        return slaDisponibilidadGaugeValue.get();
    }

    public int getIncidentesActivosGauge() {
        return incidentesActivosGaugeValue.get();
    }
}
