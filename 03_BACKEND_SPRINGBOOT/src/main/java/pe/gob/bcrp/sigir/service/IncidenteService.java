package pe.gob.bcrp.sigir.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.HistorialEstado;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.OrigenDeteccion;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.monitoring.SigirMetricsService;
import pe.gob.bcrp.sigir.repository.CategoriaIncidenteRepository;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.HistorialEstadoRepository;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;
import pe.gob.bcrp.sigir.web.dto.CambioEstadoDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteRegistroDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteResponseDTO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Implementación del ciclo de vida de incidentes regulatorios del Switch CCE.
 *
 * Gestiona el registro manual y automático de incidentes, la máquina de estados
 * ({@code REGISTRADO}, {@code EN_EVALUACION}, {@code EN_MITIGACION}, {@code RESUELTO},
 * {@code CERRADO}) y el historial inmutable de transiciones ({@link HistorialEstado}).
 * Opcionalmente publica métricas a través de {@link SigirMetricsService}.
 *
 * Los códigos de ticket tienen la forma {@code INC-yyyyMMdd-correlativo} y su correlativo se
 * mantiene en memoria.
 */
@Service
public class IncidenteService implements IIncidenteService {

    private static final Logger log = LoggerFactory.getLogger(IncidenteService.class);
    private static final AtomicLong CONTADOR_TICKETS = new AtomicLong(10001);

    private final IncidenteRepository incidenteRepository;
    private final EntidadFinancieraRepository entidadRepository;
    private final CategoriaIncidenteRepository categoriaRepository;
    private final HistorialEstadoRepository historialRepository;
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
     * @param incidenteRepository  repositorio de incidentes
     * @param entidadRepository    repositorio de entidades financieras
     * @param categoriaRepository  repositorio de categorías de incidente
     * @param historialRepository  repositorio del historial de estados
     */
    public IncidenteService(IncidenteRepository incidenteRepository,
                            EntidadFinancieraRepository entidadRepository,
                            CategoriaIncidenteRepository categoriaRepository,
                            HistorialEstadoRepository historialRepository) {
        this.incidenteRepository = incidenteRepository;
        this.entidadRepository = entidadRepository;
        this.categoriaRepository = categoriaRepository;
        this.historialRepository = historialRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Transactional(readOnly = true)
    public List<IncidenteResponseDTO> listarTodos() {
        return incidenteRepository.findAll().stream()
                .map(this::mapearADto)
                .collect(Collectors.toList());
    }

    /**
     * {@inheritDoc}
     *
     * El filtrado por estado distinto de {@code CERRADO} se realiza en memoria sobre el resultado de
     * {@code findAll()}.
     */
    @Transactional(readOnly = true)
    public List<IncidenteResponseDTO> listarActivos() {
        return incidenteRepository.findAll().stream()
                .filter(i -> i.getEstadoActual() != EstadoIncidente.CERRADO)
                .map(this::mapearADto)
                .collect(Collectors.toList());
    }

    /**
     * {@inheritDoc}
     */
    @Transactional(readOnly = true)
    public IncidenteResponseDTO obtenerPorId(Long id) {
        Incidente inc = incidenteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incidente no encontrado con ID: " + id));
        return mapearADto(inc);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional(readOnly = true)
    public boolean existeIncidenteAbiertoParaEntidad(Long idEntidad) {
        return incidenteRepository.existeIncidenteAbiertoParaEntidad(idEntidad);
    }

    /**
     * {@inheritDoc}
     *
     * El incidente se crea con origen {@code MANUAL_OPERADOR}, estado {@code REGISTRADO}, fecha de
     * detección igual al instante actual y un ticket generado automáticamente. Registra el historial
     * inicial y, si hay servicio de métricas, incrementa el contador de incidentes manuales.
     */
    @Transactional
    public IncidenteResponseDTO registrarIncidenteManual(IncidenteRegistroDTO dto, String usuario) {
        EntidadFinanciera entidad = entidadRepository.findById(dto.getIdEntidad())
                .orElseThrow(() -> new IllegalArgumentException("Entidad no encontrada con ID: " + dto.getIdEntidad()));

        CategoriaIncidente categoria = categoriaRepository.findByCodigoNormativo(dto.getCodigoCategoria())
                .orElseThrow(() -> new IllegalArgumentException("Categoría no válida: " + dto.getCodigoCategoria()));

        if (incidenteRepository.existeIncidenteAbiertoParaEntidad(entidad.getIdEntidad())) {
            throw new IllegalStateException("La entidad ya cuenta con un incidente activo no cerrado.");
        }

        String ticket = generarCodigoTicket();

        Incidente inc = Incidente.builder()
                .codigoTicket(ticket)
                .entidad(entidad)
                .categoria(categoria)
                .severidad(dto.getSeveridad())
                .origenDeteccion(OrigenDeteccion.MANUAL_OPERADOR)
                .estadoActual(EstadoIncidente.REGISTRADO)
                .fechaHoraInicio(dto.getFechaHoraInicio())
                .fechaHoraDeteccion(LocalDateTime.now())
                .servicioAfectado(dto.getServicioAfectado())
                .descripcionDetallada(dto.getDescripcionDetallada())
                .impactoEstimadoUsuarios(dto.getImpactoEstimadoUsuarios())
                .usuarioCreador(usuario)
                .build();

        Incidente guardado = incidenteRepository.save(inc);

        // Registro de Auditoría Inmutable
        registrarHistorial(guardado, null, EstadoIncidente.REGISTRADO, usuario, "Registro manual ingresado por operador NOC.");
        if (metricsService != null) metricsService.registrarIncidenteManual();

        log.info("Incidente creado manualmente: Ticket {} por usuario {}", ticket, usuario);
        return mapearADto(guardado);
    }

    /**
     * {@inheritDoc}
     *
     * Usa la categoría normativa {@code DISP_SERV}, que se crea si no existe. El incidente se crea con
     * severidad {@code CRITICA}, origen {@code AUTOMATICO}, servicio afectado
     * {@code SWITCH_PAGOS_INTEROPERABLES}, impacto estimado fijo de 1000 usuarios, inicio un minuto antes
     * de la detección y usuario creador {@code SISTEMA_TELEMETRIA_DAEMON}. No valida si ya existe un
     * incidente abierto; esa verificación corresponde al invocador.
     */
    @Transactional
    public Incidente registrarIncidenteAutomatico(EntidadFinanciera entidad, String motivoFalla, String trazaError) {
        CategoriaIncidente catDisp = categoriaRepository.findByCodigoNormativo("DISP_SERV")
                .orElseGet(() -> categoriaRepository.save(
                        CategoriaIncidente.builder()
                                .codigoNormativo("DISP_SERV")
                                .nombre("Disponibilidad de Servicios")
                                .descripcion("Caída o interrupción de APIs")
                                .esDeteccionAutomatica(true)
                                .build()
                ));

        String ticket = generarCodigoTicket();

        Incidente inc = Incidente.builder()
                .codigoTicket(ticket)
                .entidad(entidad)
                .categoria(catDisp)
                .severidad(Severidad.CRITICA)
                .origenDeteccion(OrigenDeteccion.AUTOMATICO)
                .estadoActual(EstadoIncidente.REGISTRADO)
                .fechaHoraInicio(LocalDateTime.now().minusMinutes(1))
                .fechaHoraDeteccion(LocalDateTime.now())
                .servicioAfectado("SWITCH_PAGOS_INTEROPERABLES")
                .descripcionDetallada("Caída detectada automáticamente por el monitor de telemetría. Motivo: " + motivoFalla + " | Detalle: " + trazaError)
                .impactoEstimadoUsuarios(1000)
                .usuarioCreador("SISTEMA_TELEMETRIA_DAEMON")
                .build();

        Incidente guardado = incidenteRepository.save(inc);

        registrarHistorial(guardado, null, EstadoIncidente.REGISTRADO, "SISTEMA_TELEMETRIA_DAEMON", "Auto-Detección por sondeo de salud fallido.");
        if (metricsService != null) metricsService.registrarIncidenteAutomatico();

        log.warn("Incidente automático registrado: Ticket {} para entidad {}", ticket, entidad.getNombreComercial());
        return guardado;
    }

    /**
     * {@inheritDoc}
     *
     * Al pasar a {@code RESUELTO} o {@code CERRADO} se establece la fecha de solución con el valor del
     * DTO o, si es nulo, con el instante actual.
     */
    @Transactional
    public IncidenteResponseDTO cambiarEstado(Long idIncidente, CambioEstadoDTO dto, String usuario) {
        Incidente inc = incidenteRepository.findById(idIncidente)
                .orElseThrow(() -> new IllegalArgumentException("Incidente no encontrado con ID: " + idIncidente));

        EstadoIncidente estadoAnterior = inc.getEstadoActual();
        EstadoIncidente estadoNuevo = dto.getNuevoEstado();

        validarTransicionEstado(estadoAnterior, estadoNuevo);

        inc.setEstadoActual(estadoNuevo);

        if (estadoNuevo == EstadoIncidente.RESUELTO || estadoNuevo == EstadoIncidente.CERRADO) {
            inc.setFechaHoraSolucion(dto.getFechaHoraSolucion() != null ? dto.getFechaHoraSolucion() : LocalDateTime.now());
        }

        Incidente actualizado = incidenteRepository.save(inc);
        registrarHistorial(actualizado, estadoAnterior, estadoNuevo, usuario, dto.getComentarioTecnico());

        log.info("Incidente {} avanzó de {} a {} por {}", inc.getCodigoTicket(), estadoAnterior, estadoNuevo, usuario);
        return mapearADto(actualizado);
    }

    /**
     * {@inheritDoc}
     *
     * No verifica que el incidente exista: para un identificador inexistente devuelve una lista vacía.
     */
    @Transactional(readOnly = true)
    public List<HistorialEstado> obtenerTrazabilidad(Long idIncidente) {
        return historialRepository.findByIncidenteIdIncidenteOrderByFechaTransicionAsc(idIncidente);
    }

    /**
     * Persiste un registro inmutable de historial para una transición de estado. El estado anterior
     * es nulo en el registro inicial del incidente.
     */
    private void registrarHistorial(Incidente inc, EstadoIncidente ant, EstadoIncidente nuevo, String usuario, String comentario) {
        HistorialEstado h = HistorialEstado.builder()
                .incidente(inc)
                .estadoAnterior(ant != null ? ant.name() : null)
                .estadoNuevo(nuevo.name())
                .fechaTransicion(LocalDateTime.now())
                .usuarioResponsable(usuario)
                .comentarioTecnico(comentario)
                .build();
        historialRepository.save(h);
    }

    /**
     * Valida la máquina de estados. Transiciones permitidas: {@code REGISTRADO} hacia
     * {@code EN_EVALUACION} o {@code EN_MITIGACION}; {@code EN_EVALUACION} hacia {@code EN_MITIGACION}
     * o {@code RESUELTO}; {@code EN_MITIGACION} hacia {@code RESUELTO}; {@code RESUELTO} hacia
     * {@code CERRADO} o de vuelta a {@code EN_MITIGACION}. {@code CERRADO} es terminal.
     */
    private void validarTransicionEstado(EstadoIncidente actual, EstadoIncidente destino) {
        if (actual == destino) {
            throw new IllegalArgumentException("El incidente ya se encuentra en estado: " + actual);
        }

        boolean valida = false;
        switch (actual) {
            case REGISTRADO -> valida = (destino == EstadoIncidente.EN_EVALUACION || destino == EstadoIncidente.EN_MITIGACION);
            case EN_EVALUACION -> valida = (destino == EstadoIncidente.EN_MITIGACION || destino == EstadoIncidente.RESUELTO);
            case EN_MITIGACION -> valida = (destino == EstadoIncidente.RESUELTO);
            case RESUELTO -> valida = (destino == EstadoIncidente.CERRADO || destino == EstadoIncidente.EN_MITIGACION);
            case CERRADO -> valida = false; // Estado terminal inmutable
        }

        if (!valida) {
            throw new IllegalStateException("Transición inválida de " + actual + " hacia " + destino);
        }
    }

    /**
     * Genera el código de ticket {@code INC-yyyyMMdd-correlativo} a partir de la fecha actual y de un
     * contador atómico en memoria (se reinicia al reiniciar la aplicación).
     */
    private String generarCodigoTicket() {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long correlativo = CONTADOR_TICKETS.getAndIncrement();
        return "INC-" + fecha + "-" + correlativo;
    }

    /**
     * Convierte la entidad {@link Incidente} en su DTO de respuesta, aplanando los datos de entidad
     * y categoría.
     */
    private IncidenteResponseDTO mapearADto(Incidente i) {
        return IncidenteResponseDTO.builder()
                .idIncidente(i.getIdIncidente())
                .codigoTicket(i.getCodigoTicket())
                .idEntidad(i.getEntidad().getIdEntidad())
                .codigoBcrpEntidad(i.getEntidad().getCodigoBcrp())
                .nombreEntidad(i.getEntidad().getNombreComercial())
                .codigoCategoria(i.getCategoria().getCodigoNormativo())
                .nombreCategoria(i.getCategoria().getNombre())
                .severidad(i.getSeveridad())
                .origenDeteccion(i.getOrigenDeteccion())
                .estadoActual(i.getEstadoActual())
                .fechaHoraInicio(i.getFechaHoraInicio())
                .fechaHoraDeteccion(i.getFechaHoraDeteccion())
                .fechaHoraSolucion(i.getFechaHoraSolucion())
                .servicioAfectado(i.getServicioAfectado())
                .descripcionDetallada(i.getDescripcionDetallada())
                .impactoEstimadoUsuarios(i.getImpactoEstimadoUsuarios())
                .usuarioCreador(i.getUsuarioCreador())
                .fechaCreacion(i.getFechaCreacion())
                .build();
    }
}
