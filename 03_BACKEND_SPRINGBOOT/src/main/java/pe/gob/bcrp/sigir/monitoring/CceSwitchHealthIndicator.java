package pe.gob.bcrp.sigir.monitoring;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Indicador de salud operativo personalizado para el Switch Interbancario CCE y entidades reguladas.
 * Expone métricas y estado real en el endpoint /actuator/health.
 */
@Component("cceSwitch")
public class CceSwitchHealthIndicator implements HealthIndicator {

    private static final double META_SLA_BCRP = 99.90;

    private final EntidadFinancieraRepository entidadRepository;
    private final IncidenteRepository incidenteRepository;
    private final SigirMetricsService metricsService;

    /**
     * Crea el indicador con sus dependencias.
     *
     * @param entidadRepository   repositorio de entidades financieras
     * @param incidenteRepository repositorio de incidentes
     * @param metricsService      servicio de métricas que se actualiza en cada verificación
     */
    public CceSwitchHealthIndicator(EntidadFinancieraRepository entidadRepository,
                                    IncidenteRepository incidenteRepository,
                                    SigirMetricsService metricsService) {
        this.entidadRepository = entidadRepository;
        this.incidenteRepository = incidenteRepository;
        this.metricsService = metricsService;
    }

    /**
     * Evalúa el estado operativo del Switch CCE. Cuenta las entidades activas y los incidentes no
     * cerrados, estima el SLA como {@code max(95, 100 - críticos * 0.24 - otros * 0.08)} y actualiza los
     * gauges de {@link SigirMetricsService}. Devuelve {@code UP} con detalles (estado operativo, entidades
     * supervisadas, incidentes abiertos y críticos, SLA estimado y si cumple el umbral BCRP de 99.90) o
     * {@code DOWN} con la excepción si falla la consulta al repositorio.
     *
     * @return el estado de salud con sus detalles
     */
    @Override
    public Health health() {
        try {
            long entidadesActivas = entidadRepository.findByActivoTrue().size();
            List<Incidente> abiertos = incidenteRepository.findAll().stream()
                    .filter(i -> i.getEstadoActual() != EstadoIncidente.CERRADO)
                    .toList();

            long criticos = abiertos.stream()
                    .filter(i -> i.getSeveridad() == Severidad.CRITICA)
                    .count();

            double slaEstimado = Math.max(95.0, 100.0 - (criticos * 0.24) - ((abiertos.size() - criticos) * 0.08));
            metricsService.actualizarEstadoOperativo(abiertos.size(), slaEstimado);

            String estadoOperativo = criticos > 0 ? "DEGRADADO_CON_CONTINGENCIA" : "OPERATIVO_ESTABLE";

            return Health.up()
                    .withDetail("sistema", "SIGIR - Switch Central CCE")
                    .withDetail("normativa", "Circular BCRP N° 0014-2023")
                    .withDetail("estadoOperativo", estadoOperativo)
                    .withDetail("entidadesSupervisadas", entidadesActivas)
                    .withDetail("incidentesAbiertos", abiertos.size())
                    .withDetail("incidentesCriticos", criticos)
                    .withDetail("slaEstimadoPorcentaje", Math.round(slaEstimado * 100.0) / 100.0)
                    .withDetail("cumpleUmbralBcrp", slaEstimado >= META_SLA_BCRP)
                    .withDetail("ultimaVerificacion", LocalDateTime.now().toString())
                    .build();
        } catch (Exception ex) {
            return Health.down(ex)
                    .withDetail("sistema", "SIGIR - Switch Central CCE")
                    .withDetail("error", "Falla consultando estado operativo CCE en repositorio")
                    .build();
        }
    }
}
