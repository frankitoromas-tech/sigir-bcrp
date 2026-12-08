package pe.gob.bcrp.sigir.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.entity.ReporteBCRP;
import pe.gob.bcrp.sigir.monitoring.SigirMetricsService;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;
import pe.gob.bcrp.sigir.repository.ReporteBCRPRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Servicio que compila el reporte normativo SFT dirigido al BCRP.
 *
 * Genera un archivo de texto plano con un registro {@code HEADER}, un registro {@code DETALLE}
 * por incidente reportable y un registro {@code FOOTER} con el hash SHA-256 del contenido
 * anterior, como sello de integridad. El reporte se persiste como {@link ReporteBCRP} con estado
 * de envío {@code PENDIENTE}.
 */
@Service
public class SftReportService {

    private static final Logger log = LoggerFactory.getLogger(SftReportService.class);
    private static final DateTimeFormatter FORMATO_NORM = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final IncidenteRepository incidenteRepository;
    private final ReporteBCRPRepository reporteRepository;
    private SigirMetricsService metricsService;

    /**
     * Inyecta el servicio de métricas. Es opcional: si no está disponible no se publican métricas.
     *
     * @param metricsService servicio de métricas Micrometer
     */
    @Autowired(required = false)
    public void setMetricsService(SigirMetricsService metricsService) {
        this.metricsService = metricsService;
    }

    /**
     * Crea el servicio con sus repositorios.
     *
     * @param incidenteRepository repositorio de incidentes
     * @param reporteRepository   repositorio de reportes BCRP
     */
    public SftReportService(IncidenteRepository incidenteRepository, ReporteBCRPRepository reporteRepository) {
        this.incidenteRepository = incidenteRepository;
        this.reporteRepository = reporteRepository;
    }

    /**
     * Genera y persiste el reporte SFT con todos los incidentes que el repositorio considera listos
     * para reporte normativo.
     *
     * @param usuarioEjecutor usuario que solicita la generación del reporte
     * @return el reporte persistido, con su número de envío y hash SHA-256
     */
    @Transactional
    public ReporteBCRP generarReporteNormativoSFT(String usuarioEjecutor) {
        List<Incidente> cerrados = incidenteRepository.findIncidentesListosParaReporteNormativo();
        return compilarLote(cerrados, usuarioEjecutor);
    }

    /** Variante APF2 con filtros opcionales por rango de fechas e idEntidad (mantiene formato HEADER/DETALLE/FOOTER). */
    /**
     * Variante de {@link #generarReporteNormativoSFT(String)} con filtros opcionales. El filtro de
     * fechas solo se aplica si {@code desde} y {@code hasta} son ambos no nulos y compara la fecha de
     * inicio del incidente (extremos incluidos). El filtro por entidad se aplica si {@code idEntidad}
     * no es nulo.
     *
     * @param usuarioEjecutor usuario que solicita la generación del reporte
     * @param desde           límite inferior de la fecha de inicio; puede ser nulo
     * @param hasta           límite superior de la fecha de inicio; puede ser nulo
     * @param idEntidad       identificador de la entidad a filtrar; puede ser nulo
     * @return el reporte persistido, con su número de envío y hash SHA-256
     */
    @Transactional
    public ReporteBCRP generarReporteNormativoSFTConFiltros(String usuarioEjecutor,
                                                           java.time.LocalDateTime desde,
                                                           java.time.LocalDateTime hasta,
                                                           Long idEntidad) {
        List<Incidente> cerrados = incidenteRepository.findIncidentesListosParaReporteNormativo();
        if (desde != null && hasta != null) {
            cerrados = cerrados.stream()
                    .filter(i -> !i.getFechaHoraInicio().isBefore(desde) && !i.getFechaHoraInicio().isAfter(hasta))
                    .toList();
        }
        if (idEntidad != null) {
            cerrados = cerrados.stream()
                    .filter(i -> i.getEntidad().getIdEntidad().equals(idEntidad))
                    .toList();
        }
        return compilarLote(cerrados, usuarioEjecutor);
    }

    /**
     * Compila el contenido del archivo SFT. Formato de registros separados por {@code |}:
     * {@code HEADER|NUM_ENVIO|TIMESTAMP|CANTIDAD} y
     * {@code DETALLE|TICKET|COD_ENTIDAD|ENTIDAD|CATEGORIA|SEVERIDAD|FECHA_INI|FECHA_FIN|ORIGEN|SERVICIO}.
     * El pie {@code FOOTER|SHA256} contiene el hash calculado sobre HEADER y DETALLE. Persiste el reporte
     * e incrementa la métrica de reportes compilados si hay servicio de métricas.
     */
    private ReporteBCRP compilarLote(List<Incidente> cerrados, String usuarioEjecutor) {
        String timestamp = LocalDateTime.now().format(FORMATO_NORM);
        String numeroEnvio = "SFT-BCRP-" + timestamp;

        StringBuilder sb = new StringBuilder();

        // 1. REGISTRO HEADER (Cabecera): HEADER|NUM_ENVIO|TIMESTAMP|CANTIDAD_REGISTROS
        sb.append("HEADER|")
          .append(numeroEnvio).append("|")
          .append(timestamp).append("|")
          .append(cerrados.size()).append("\n");

        // 2. REGISTROS DETALLE: DETALLE|TICKET|COD_ENTIDAD|ENTIDAD|CATEGORIA|SEVERIDAD|FECHA_INI|FECHA_FIN|ORIGEN|SERVICIO
        for (Incidente inc : cerrados) {
            String fechaFinStr = inc.getFechaHoraSolucion() != null 
                    ? inc.getFechaHoraSolucion().format(FORMATO_NORM) 
                    : "NO_RESUELTO";

            sb.append("DETALLE|")
              .append(inc.getCodigoTicket()).append("|")
              .append(inc.getEntidad().getCodigoBcrp()).append("|")
              .append(inc.getEntidad().getNombreComercial()).append("|")
              .append(inc.getCategoria().getCodigoNormativo()).append("|")
              .append(inc.getSeveridad().name()).append("|")
              .append(inc.getFechaHoraInicio().format(FORMATO_NORM)).append("|")
              .append(fechaFinStr).append("|")
              .append(inc.getOrigenDeteccion().name()).append("|")
              .append(inc.getServicioAfectado())
              .append("\n");
        }

        // 3. REGISTRO FOOTER (Pie con Hash SHA-256 de Integridad)
        String cuerpo = sb.toString();
        String sha256 = calcularHashSha256(cuerpo);
        sb.append("FOOTER|").append(sha256);

        ReporteBCRP reporte = ReporteBCRP.builder()
                .numeroEnvio(numeroEnvio)
                .fechaGeneracion(LocalDateTime.now())
                .nombreArchivo("INCIDENTES_SFT_" + timestamp + ".txt")
                .totalRegistros(cerrados.size())
                .hashSha256(sha256)
                .estadoEnvio("PENDIENTE")
                .contenidoPlano(sb.toString())
                .usuarioGenerador(usuarioEjecutor)
                .build();

        ReporteBCRP guardado = reporteRepository.save(reporte);
        if (metricsService != null) metricsService.registrarReporteSftCompilado();
        log.info("Reporte SFT BCRP compilado exitosamente: {} con Hash SHA-256: {}", numeroEnvio, sha256);
        return guardado;
    }

    /**
     * Lista todos los reportes BCRP generados.
     *
     * @return lista de reportes persistidos
     */
    @Transactional(readOnly = true)
    public List<ReporteBCRP> listarReportes() {
        return reporteRepository.findAll();
    }

    /**
     * Obtiene un reporte BCRP por su identificador.
     *
     * @param id identificador del reporte
     * @return el reporte encontrado
     * @throws IllegalArgumentException si no existe un reporte con el identificador indicado
     */
    @Transactional(readOnly = true)
    public ReporteBCRP obtenerPorId(Long id) {
        return reporteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reporte BCRP no encontrado con ID: " + id));
    }

    /**
     * Calcula el hash SHA-256 del texto (codificado en UTF-8) y lo devuelve en hexadecimal.
     * Cualquier falla se propaga como {@link RuntimeException}.
     */
    private String calcularHashSha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error criptográfico generando hash SHA-256 del reporte BCRP", e);
        }
    }
}
