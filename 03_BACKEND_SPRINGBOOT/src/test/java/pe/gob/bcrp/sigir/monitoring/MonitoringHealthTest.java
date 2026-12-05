package pe.gob.bcrp.sigir.monitoring;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitoringHealthTest {

    @Mock
    private EntidadFinancieraRepository entidadRepository;

    @Mock
    private IncidenteRepository incidenteRepository;

    private SigirMetricsService metricsService;
    private CceSwitchHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        metricsService = new SigirMetricsService(meterRegistry);
        healthIndicator = new CceSwitchHealthIndicator(entidadRepository, incidenteRepository, metricsService);
    }

    @Test
    @DisplayName("CceSwitchHealthIndicator debe reportar UP y cumplimiento SLA >= 99.90% sin incidentes abiertos")
    void debeReportarSaludOptimaSinIncidentes() {
        when(entidadRepository.findByActivoTrue()).thenReturn(List.of(
                EntidadFinanciera.builder().idEntidad(1L).codigoBcrp("002").nombreComercial("BCP (Yape)").activo(true).build()
        ));
        when(incidenteRepository.findAll()).thenReturn(List.of());

        Health health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals("OPERATIVO_ESTABLE", health.getDetails().get("estadoOperativo"));
        assertEquals(true, health.getDetails().get("cumpleUmbralBcrp"));
        assertEquals(0, metricsService.getIncidentesActivosGauge());
    }

    @Test
    @DisplayName("CceSwitchHealthIndicator debe marcar estado DEGRADADO_CON_CONTINGENCIA cuando existe incidente crítico abierto")
    void debeActualizarMetricasConIncidenteCritico() {
        when(entidadRepository.findByActivoTrue()).thenReturn(List.of());
        when(incidenteRepository.findAll()).thenReturn(List.of(
                Incidente.builder()
                        .idIncidente(10L)
                        .codigoTicket("INC-2026-00010")
                        .severidad(Severidad.CRITICA)
                        .estadoActual(EstadoIncidente.REGISTRADO)
                        .build()
        ));

        Health health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals("DEGRADADO_CON_CONTINGENCIA", health.getDetails().get("estadoOperativo"));
        assertEquals(1, health.getDetails().get("incidentesAbiertos"));
        assertEquals(false, health.getDetails().get("cumpleUmbralBcrp"));
        assertTrue(metricsService.getSlaActual() < 99.90);
    }

    @Test
    @DisplayName("CorrelationIdFilter debe Propagar X-Correlation-Id y limpiar MDC tras completar petición")
    void debePropagarCorrelationIdYLimpiarMdc() throws Exception {
        CorrelationIdFilter filter = new CorrelationIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/incidentes");
        request.addHeader(CorrelationIdFilter.HEADER_CORRELATION_ID, "bcrp-trace-99");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> assertEquals("bcrp-trace-99", MDC.get(CorrelationIdFilter.MDC_TRACE_ID));

        filter.doFilter(request, response, chain);

        assertEquals("bcrp-trace-99", response.getHeader(CorrelationIdFilter.HEADER_CORRELATION_ID));
        assertNull(MDC.get(CorrelationIdFilter.MDC_TRACE_ID));
    }
}
