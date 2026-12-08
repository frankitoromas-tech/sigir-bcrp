package pe.gob.bcrp.sigir.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;
import pe.gob.bcrp.sigir.web.dto.EntidadSaludDTO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio de aplicación para la gestión del catálogo de entidades financieras supervisadas
 * por el BCRP y para el cálculo de su estado de salud operativo.
 *
 * Encapsula el acceso a {@link EntidadFinancieraRepository} y, de forma opcional, a
 * {@link IncidenteRepository} para derivar el estado de salud a partir de los incidentes abiertos.
 */
@Service
public class EntidadFinancieraService {

    private final EntidadFinancieraRepository entidadRepository;
    private final IncidenteRepository incidenteRepository;

    /**
     * Constructor de conveniencia que delega en el constructor principal con
     * {@code incidenteRepository} nulo. En ese caso el monitoreo de salud no consulta incidentes
     * abiertos y todas las entidades se reportan como saludables.
     *
     * @param entidadRepository repositorio de entidades financieras
     */
    public EntidadFinancieraService(EntidadFinancieraRepository entidadRepository) {
        this(entidadRepository, null);
    }

    /**
     * Constructor principal utilizado por Spring para la inyección de dependencias.
     *
     * @param entidadRepository   repositorio de entidades financieras
     * @param incidenteRepository repositorio de incidentes, usado para determinar el estado de salud
     *                            de cada entidad
     */
    @Autowired
    public EntidadFinancieraService(EntidadFinancieraRepository entidadRepository,
                                    IncidenteRepository incidenteRepository) {
        this.entidadRepository = entidadRepository;
        this.incidenteRepository = incidenteRepository;
    }

    /**
     * Lista todas las entidades financieras registradas, activas o no.
     *
     * @return lista completa de entidades financieras
     */
    @Transactional(readOnly = true)
    public List<EntidadFinanciera> listarTodas() {
        return entidadRepository.findAll();
    }

    /**
     * Lista únicamente las entidades financieras marcadas como activas.
     *
     * @return lista de entidades con {@code activo = true}
     */
    @Transactional(readOnly = true)
    public List<EntidadFinanciera> listarActivas() {
        return entidadRepository.findByActivoTrue();
    }

    /**
     * Obtiene una entidad financiera por su identificador.
     *
     * @param id identificador de la entidad
     * @return la entidad financiera encontrada
     * @throws IllegalArgumentException si no existe una entidad con el identificador indicado
     */
    @Transactional(readOnly = true)
    public EntidadFinanciera obtenerPorId(Long id) {
        return entidadRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Entidad financiera no encontrada con ID: " + id));
    }

    /**
     * Registra o actualiza una entidad financiera. Cuando la entidad es nueva (sin identificador)
     * se valida que no exista otra con el mismo código BCRP.
     *
     * @param entidad entidad financiera a persistir
     * @return la entidad persistida
     * @throws IllegalArgumentException si la entidad es nueva y ya existe una con el mismo código BCRP
     */
    @Transactional
    public EntidadFinanciera guardar(EntidadFinanciera entidad) {
        if (entidad.getIdEntidad() == null && entidadRepository.existsByCodigoBcrp(entidad.getCodigoBcrp())) {
            throw new IllegalArgumentException("Ya existe una entidad registrada con el código BCRP: " + entidad.getCodigoBcrp());
        }
        return entidadRepository.save(entidad);
    }

    /**
     * Construye el tablero de salud de las entidades activas. Para cada entidad se consultan sus
     * incidentes abiertos: sin incidentes el estado es {@code SALUDABLE}; con incidentes abiertos es
     * {@code DEGRADADO}, o {@code CAIDO} si alguno tiene severidad {@link Severidad#CRITICA}.
     *
     * La latencia informada es referencial: un valor aleatorio entre 18 y 42 ms para entidades
     * saludables, 480 ms si están degradadas y 0 ms si están caídas. No corresponde a una medición real
     * del sondeo. El campo de último sondeo se rellena con la hora actual ({@code HH:mm:ss}).
     *
     * @return lista de DTO con el estado de salud de cada entidad activa
     */
    @Transactional(readOnly = true)
    public List<EntidadSaludDTO> obtenerMonitoreoSalud() {
        List<EntidadFinanciera> activas = entidadRepository.findByActivoTrue();
        String ahora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));

        return activas.stream().map(e -> {
            List<Incidente> abiertos = (incidenteRepository != null && e.getIdEntidad() != null)
                    ? incidenteRepository.findIncidentesAbiertosPorEntidad(e.getIdEntidad())
                    : Collections.emptyList();
            int cantActivos = abiertos != null ? abiertos.size() : 0;
            String estadoSalud = "SALUDABLE";
            int latencia = 18 + (int) (Math.random() * 25);

            if (cantActivos > 0) {
                boolean tieneCritico = abiertos.stream().anyMatch(i -> i.getSeveridad() == Severidad.CRITICA);
                estadoSalud = tieneCritico ? "CAIDO" : "DEGRADADO";
                latencia = tieneCritico ? 0 : 480;
            }

            return EntidadSaludDTO.builder()
                    .idEntidad(e.getIdEntidad())
                    .codigoBcrp(e.getCodigoBcrp())
                    .nombreComercial(e.getNombreComercial())
                    .canalInteroperable(e.getCanalInteroperable())
                    .estadoSalud(estadoSalud)
                    .latenciaMs(latencia)
                    .incidentesActivos(cantActivos)
                    .ultimoSondeo(ahora)
                    .build();
        }).collect(Collectors.toList());
    }
}
