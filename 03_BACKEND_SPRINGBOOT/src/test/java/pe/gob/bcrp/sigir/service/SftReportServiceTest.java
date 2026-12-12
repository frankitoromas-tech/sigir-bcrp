package pe.gob.bcrp.sigir.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.entity.ReporteBCRP;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.OrigenDeteccion;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;
import pe.gob.bcrp.sigir.repository.ReporteBCRPRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SftReportServiceTest {

    @Mock
    private IncidenteRepository incidenteRepository;

    @Mock
    private ReporteBCRPRepository reporteRepository;

    @Mock
    private AuditEventService auditEventService;

    @InjectMocks
    private SftReportService sftReportService;

    private Incidente incidenteCerrado;

    @BeforeEach
    void setUp() {
        EntidadFinanciera entidad = EntidadFinanciera.builder()
                .idEntidad(1L)
                .codigoBcrp("002")
                .razonSocial("Banco de Crédito del Perú")
                .nombreComercial("BCP (Yape)")
                .canalInteroperable("BILLETERA_MOVIL")
                .activo(true)
                .build();

        CategoriaIncidente categoria = CategoriaIncidente.builder()
                .idCategoria(1L)
                .codigoNormativo("DISP_SERV")
                .nombre("Disponibilidad de Servicios")
                .descripcion("Caída de APIs")
                .esDeteccionAutomatica(true)
                .build();

        incidenteCerrado = Incidente.builder()
                .idIncidente(50L)
                .codigoTicket("INC-20260903-10001")
                .entidad(entidad)
                .categoria(categoria)
                .severidad(Severidad.CRITICA)
                .origenDeteccion(OrigenDeteccion.AUTOMATICO)
                .estadoActual(EstadoIncidente.CERRADO)
                .fechaHoraInicio(LocalDateTime.of(2026, 9, 3, 10, 0))
                .fechaHoraDeteccion(LocalDateTime.of(2026, 9, 3, 10, 1))
                .fechaHoraSolucion(LocalDateTime.of(2026, 9, 3, 10, 45))
                .servicioAfectado("SWITCH_PAGOS")
                .descripcionDetallada("Falla mitigada")
                .usuarioCreador("SISTEMA_DAEMON")
                .build();
    }

    @Test
    @DisplayName("Debe compilar reporte SFT BCRP con estructura delimitada por pipes y hash SHA-256 válido")
    void testGenerarReporteNormativoConRegistros() {
        when(incidenteRepository.findIncidentesListosParaReporteNormativo()).thenReturn(List.of(incidenteCerrado));
        when(reporteRepository.save(any(ReporteBCRP.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AuditActor actor = new AuditActor("auditor.bcrp", "AUDITOR");

        ReporteBCRP reporte = sftReportService.generarReporteNormativoSFT(actor);

        assertNotNull(reporte);
        assertEquals(1, reporte.getTotalRegistros());
        assertEquals("PENDIENTE", reporte.getEstadoEnvio());
        assertEquals("auditor.bcrp", reporte.getUsuarioGenerador());
        assertNotNull(reporte.getHashSha256());
        assertEquals(64, reporte.getHashSha256().length(), "El hash SHA-256 debe tener exactamente 64 caracteres hexadecimales");

        String texto = reporte.getContenidoPlano();
        assertTrue(texto.contains("HEADER|SFT-BCRP-"), "Debe contener cabecera normativa con número de envío");
        assertTrue(texto.contains("DETALLE|INC-20260903-10001|002|BCP (Yape)|DISP_SERV|CRITICA"), "Debe contener detalle formateado");
        assertTrue(texto.contains("FOOTER|" + reporte.getHashSha256()), "El pie debe incluir el hash SHA-256 de integridad");

        ArgumentCaptor<AuditActor> actorCaptor = ArgumentCaptor.forClass(AuditActor.class);
        ArgumentCaptor<Map> detailsCaptor = ArgumentCaptor.forClass(Map.class);
        InOrder inOrder = inOrder(reporteRepository, auditEventService);
        inOrder.verify(reporteRepository, times(1)).save(any(ReporteBCRP.class));
        inOrder.verify(auditEventService).registrar(
                eq(AuditEventType.SFT_REPORT_GENERATED),
                eq(AuditEventOutcome.SUCCESS),
                actorCaptor.capture(),
                eq("SFT_REPORT"),
                eq(reporte.getNumeroEnvio()),
                isNull(),
                detailsCaptor.capture());
        assertEquals(actor, actorCaptor.getValue());
        assertEquals(Map.of("numeroEnvio", reporte.getNumeroEnvio(), "totalRegistros", 1),
                detailsCaptor.getValue());
        assertFalse(detailsCaptor.getValue().containsValue(reporte.getContenidoPlano()),
                "Audit metadata must not contain the report body");
    }

    @Test
    @DisplayName("Debe compilar reporte SFT vacío correctamente cuando no hay incidentes cerrados")
    void testGenerarReporteNormativoVacio() {
        when(incidenteRepository.findIncidentesListosParaReporteNormativo()).thenReturn(Collections.emptyList());
        when(reporteRepository.save(any(ReporteBCRP.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReporteBCRP reporte = sftReportService.generarReporteNormativoSFT("operador.noc");

        assertNotNull(reporte);
        assertEquals(0, reporte.getTotalRegistros());
        assertNotNull(reporte.getHashSha256());
        assertTrue(reporte.getContenidoPlano().contains("|0\nFOOTER|"), "El conteo en header debe ser 0");
        verify(auditEventService).registrar(
                eq(AuditEventType.SFT_REPORT_GENERATED),
                eq(AuditEventOutcome.SUCCESS),
                eq(new AuditActor("operador.noc", null)),
                eq("SFT_REPORT"),
                eq(reporte.getNumeroEnvio()),
                isNull(),
                eq(Map.of("numeroEnvio", reporte.getNumeroEnvio(), "totalRegistros", 0)));
    }
}
