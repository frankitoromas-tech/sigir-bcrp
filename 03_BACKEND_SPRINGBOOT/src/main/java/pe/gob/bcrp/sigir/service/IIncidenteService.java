package pe.gob.bcrp.sigir.service;

import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.HistorialEstado;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.web.dto.CambioEstadoDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteRegistroDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteResponseDTO;

import java.util.List;

/**
 * Puerto de Entrada (Inbound Port) para la Gestión del Ciclo de Vida de Incidentes.
 * Aplica principios de Arquitectura Hexagonal y Clean Architecture.
 */
public interface IIncidenteService {

    /**
     * Lista todos los incidentes registrados, sin importar su estado.
     *
     * @return lista de incidentes en formato DTO de respuesta
     */
    List<IncidenteResponseDTO> listarTodos();

    /**
     * Lista los incidentes que aún no han sido cerrados (estado distinto de {@code CERRADO}).
     *
     * @return lista de incidentes activos en formato DTO de respuesta
     */
    List<IncidenteResponseDTO> listarActivos();

    /**
     * Obtiene un incidente por su identificador.
     *
     * @param id identificador del incidente
     * @return el incidente en formato DTO de respuesta
     * @throws IllegalArgumentException si no existe un incidente con el identificador indicado
     */
    IncidenteResponseDTO obtenerPorId(Long id);

    /**
     * Indica si la entidad financiera tiene al menos un incidente abierto (no cerrado).
     *
     * @param idEntidad identificador de la entidad financiera
     * @return {@code true} si existe un incidente abierto para la entidad
     */
    boolean existeIncidenteAbiertoParaEntidad(Long idEntidad);

    /**
     * Registra un incidente ingresado manualmente por un operador. El incidente nace en estado
     * {@code REGISTRADO} y se genera su primer registro de historial.
     *
     * @param dto     datos del incidente a registrar
     * @param usuario usuario operador que realiza el registro
     * @return el incidente creado en formato DTO de respuesta
     * @throws IllegalArgumentException si la entidad o la categoría indicadas no existen
     * @throws IllegalStateException    si la entidad ya cuenta con un incidente activo no cerrado
     */
    IncidenteResponseDTO registrarIncidenteManual(IncidenteRegistroDTO dto, String usuario);

    /**
     * Registra un incidente detectado automáticamente por el worker de telemetría.
     *
     * @param entidad     entidad financiera afectada
     * @param motivoFalla motivo resumido de la falla detectada
     * @param trazaError  detalle técnico o traza asociada a la falla
     * @return el incidente creado
     */
    Incidente registrarIncidenteAutomatico(EntidadFinanciera entidad, String motivoFalla, String trazaError);

    /**
     * Cambia el estado de un incidente validando la máquina de estados y registrando la transición
     * en el historial.
     *
     * @param idIncidente identificador del incidente
     * @param dto         datos del cambio (nuevo estado, comentario técnico y fecha de solución opcional)
     * @param usuario     usuario responsable de la transición
     * @return el incidente actualizado en formato DTO de respuesta
     * @throws IllegalArgumentException si el incidente no existe o ya se encuentra en el estado solicitado
     * @throws IllegalStateException    si la transición solicitada no es válida
     */
    IncidenteResponseDTO cambiarEstado(Long idIncidente, CambioEstadoDTO dto, String usuario);

    /**
     * Obtiene el historial de transiciones de estado de un incidente, ordenado de la más antigua
     * a la más reciente.
     *
     * @param idIncidente identificador del incidente
     * @return lista de registros de historial del incidente
     */
    List<HistorialEstado> obtenerTrazabilidad(Long idIncidente);
}
