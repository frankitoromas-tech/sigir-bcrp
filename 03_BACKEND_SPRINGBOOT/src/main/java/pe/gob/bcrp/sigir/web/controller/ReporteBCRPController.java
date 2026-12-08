package pe.gob.bcrp.sigir.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import pe.gob.bcrp.sigir.domain.entity.ReporteBCRP;
import pe.gob.bcrp.sigir.service.ReporteAnaliticoService;
import pe.gob.bcrp.sigir.service.SftReportService;
import pe.gob.bcrp.sigir.web.dto.IndisponibilidadDTO;
import pe.gob.bcrp.sigir.web.dto.KpiDashboardDTO;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Controlador REST de reportes regulatorios para el BCRP y de analítica de disponibilidad.
 *
 * <p>Base: {@code /api/v1/reportes}. Genera y descarga archivos SFT en texto plano con hash SHA-256 y expone
 * los KPIs MTTR/MTTD y uptime (RF-09). Las fechas de los filtros se reciben como texto en formato ISO-8601
 * y se interpretan con {@code LocalDateTime.parse}.</p>
 */
@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes Regulatorios BCRP", description = "Generación y descarga de archivos normativos SFT en texto plano con hash SHA-256")
public class ReporteBCRPController {

    private final SftReportService reportService;
    private final ReporteAnaliticoService analiticoService;

    /**
     * Construye el controlador con sus servicios de dominio.
     *
     * @param reportService servicio de generación de reportes normativos SFT
     * @param analiticoService servicio de analítica (indisponibilidad y KPIs)
     */
    public ReporteBCRPController(SftReportService reportService, ReporteAnaliticoService analiticoService) {
        this.reportService = reportService;
        this.analiticoService = analiticoService;
    }

    /**
     * {@code POST /api/v1/reportes/generar-sft}: compila los incidentes cerrados en el formato oficial SFT del BCRP.
     *
     * Si se envían {@code desde} y {@code hasta}, genera el reporte con filtros de rango (y entidad opcional); en caso contrario
     * genera el reporte normativo sin filtros. El usuario es el autenticado o, si no hay principal, {@code supervisor.bcrp}.
     *
     * @param userDetails usuario autenticado inyectado por Spring Security (puede ser {@code null})
     * @param desde inicio del rango en ISO-8601 (opcional; solo se aplica si también viene {@code hasta})
     * @param hasta fin del rango en ISO-8601 (opcional; solo se aplica si también viene {@code desde})
     * @param idEntidad identificador de entidad para filtrar (opcional; solo se usa junto con el rango)
     * @return HTTP 200 con el {@link ReporteBCRP} generado; una fecha no parseable provoca una excepción no
     *         específica que el manejador global convierte en HTTP 500
     */
    @PostMapping("/generar-sft")
    @Operation(summary = "Compilar lote de incidentes cerrados en formato oficial SFT BCRP (.TXT)")
    public ResponseEntity<ReporteBCRP> generarSft(@AuthenticationPrincipal UserDetails userDetails,
                                                 @RequestParam(required = false) String desde,
                                                 @RequestParam(required = false) String hasta,
                                                 @RequestParam(required = false) Long idEntidad) {
        String usuario = (userDetails != null) ? userDetails.getUsername() : "supervisor.bcrp";
        if (desde != null && hasta != null) {
            java.time.LocalDateTime d = java.time.LocalDateTime.parse(desde);
            java.time.LocalDateTime h = java.time.LocalDateTime.parse(hasta);
            return ResponseEntity.ok(reportService.generarReporteNormativoSFTConFiltros(usuario, d, h, idEntidad));
        }
        ReporteBCRP reporte = reportService.generarReporteNormativoSFT(usuario);
        return ResponseEntity.ok(reporte);
    }

    /**
     * {@code GET /api/v1/reportes}: lista el histórico de reportes generados para el BCRP.
     *
     * @return HTTP 200 con la lista de {@link ReporteBCRP}
     */
    @GetMapping
    @Operation(summary = "Listar el histórico de reportes generados para el BCRP")
    public ResponseEntity<List<ReporteBCRP>> listar() {
        return ResponseEntity.ok(reportService.listarReportes());
    }

    /**
     * {@code GET /api/v1/reportes/{id}/descargar-txt}: descarga el archivo plano {@code .TXT} del reporte.
     *
     * El contenido se codifica en UTF-8 y se envía como {@code text/plain} con {@code Content-Disposition: attachment} y el nombre
     * de archivo del reporte.
     *
     * @param id identificador del reporte (variable de ruta)
     * @return HTTP 200 con los bytes del archivo; si el reporte no existe, la excepción del servicio es mapeada por el manejador global
     */
    @GetMapping("/{id}/descargar-txt")
    @Operation(summary = "Descargar el archivo plano .TXT generado para remisión al BCRP")
    public ResponseEntity<byte[]> descargarTxt(@PathVariable Long id) {
        ReporteBCRP rep = reportService.obtenerPorId(id);
        byte[] contenido = rep.getContenidoPlano().getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + rep.getNombreArchivo() + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(contenido);
    }

    /**
     * {@code GET /api/v1/reportes/indisponibilidad}: reporte de indisponibilidad por entidad (MTTR, MTTD y uptime, RF-09).
     *
     * @param desde inicio del rango en ISO-8601 (opcional; {@code null} si se omite)
     * @param hasta fin del rango en ISO-8601 (opcional; {@code null} si se omite)
     * @return HTTP 200 con la lista de {@link IndisponibilidadDTO}, una por entidad
     */
    @GetMapping("/indisponibilidad")
    @Operation(summary = "Reporte de indisponibilidad por entidad: MTTR, MTTD y Uptime%. RF-09")
    public ResponseEntity<List<IndisponibilidadDTO>> indisponibilidad(
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta) {
        java.time.LocalDateTime d = desde != null ? java.time.LocalDateTime.parse(desde) : null;
        java.time.LocalDateTime h = hasta != null ? java.time.LocalDateTime.parse(hasta) : null;
        return ResponseEntity.ok(analiticoService.indisponibilidadPorEntidad(d, h));
    }

    /**
     * {@code GET /api/v1/reportes/kpis}: dashboard global de KPIs (totales, MTTR/MTTD global y uptime, RF-09).
     *
     * @param desde inicio del rango en ISO-8601 (opcional; {@code null} si se omite)
     * @param hasta fin del rango en ISO-8601 (opcional; {@code null} si se omite)
     * @return HTTP 200 con el {@link KpiDashboardDTO}
     */
    @GetMapping("/kpis")
    @Operation(summary = "Dashboard global de KPIs: totales, MTTR/MTTD global y Uptime. RF-09")
    public ResponseEntity<KpiDashboardDTO> kpis(
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta) {
        java.time.LocalDateTime d = desde != null ? java.time.LocalDateTime.parse(desde) : null;
        java.time.LocalDateTime h = hasta != null ? java.time.LocalDateTime.parse(hasta) : null;
        return ResponseEntity.ok(analiticoService.dashboardGlobal(d, h));
    }
}
