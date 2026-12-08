package pe.gob.bcrp.sigir.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import pe.gob.bcrp.sigir.domain.entity.HistorialEstado;
import pe.gob.bcrp.sigir.service.IncidenteService;
import pe.gob.bcrp.sigir.web.dto.CambioEstadoDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteRegistroDTO;
import pe.gob.bcrp.sigir.web.dto.IncidenteResponseDTO;

import java.util.List;

/**
 * Controlador REST de gestión de incidentes y su máquina de estados.
 *
 * <p>Base: {@code /api/v1/incidentes}. Los errores se traducen a RFC 7807 mediante
 * {@link pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler}: HTTP 400 (validación o argumento inválido),
 * HTTP 404 (recurso inexistente) y HTTP 409 (conflicto de estado).</p>
 */
@RestController
@RequestMapping("/api/v1/incidentes")
@Tag(name = "Incidentes", description = "Endpoints para la gestión, categorización y máquina de estados de incidentes")
public class IncidenteController {

    private final IncidenteService incidenteService;

    /**
     * Construye el controlador con su servicio de dominio.
     *
     * @param incidenteService servicio que implementa la lógica de incidentes
     */
    public IncidenteController(IncidenteService incidenteService) {
        this.incidenteService = incidenteService;
    }

    /**
     * {@code GET /api/v1/incidentes}: lista todos los incidentes registrados.
     *
     * @return HTTP 200 con la lista de {@link IncidenteResponseDTO}
     */
    @GetMapping
    @Operation(summary = "Listar todos los incidentes registrados")
    public ResponseEntity<List<IncidenteResponseDTO>> listarTodos() {
        return ResponseEntity.ok(incidenteService.listarTodos());
    }

    /**
     * {@code GET /api/v1/incidentes/activos}: lista los incidentes activos (no cerrados).
     *
     * @return HTTP 200 con la lista de {@link IncidenteResponseDTO} activos
     */
    @GetMapping("/activos")
    @Operation(summary = "Listar todos los incidentes activos (no cerrados) en el ecosistema de pagos")
    public ResponseEntity<List<IncidenteResponseDTO>> listarActivos() {
        return ResponseEntity.ok(incidenteService.listarActivos());
    }

    /**
     * {@code GET /api/v1/incidentes/{id}}: obtiene el detalle de un incidente.
     *
     * @param id identificador del incidente (variable de ruta)
     * @return HTTP 200 con el {@link IncidenteResponseDTO}; HTTP 404 si el servicio no encuentra el incidente
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle completo de un incidente por ID")
    public ResponseEntity<IncidenteResponseDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(incidenteService.obtenerPorId(id));
    }

    /**
     * {@code POST /api/v1/incidentes} y {@code POST /api/v1/incidentes/manual}: registra manualmente un incidente
     * (p. ej. fraude o manipulación de información).
     *
     * El usuario de auditoría es el nombre del usuario autenticado; si no hay principal, se usa el valor por defecto {@code operador.ad}.
     *
     * @param dto datos del incidente en el cuerpo JSON; se valida con {@code @Valid}
     * @param userDetails usuario autenticado inyectado por Spring Security (puede ser {@code null})
     * @return HTTP 201 (Created) con el {@link IncidenteResponseDTO} creado; HTTP 400 si falla la validación
     */
    @PostMapping({"", "/manual"})
    @Operation(summary = "Registrar manualmente un incidente (Fraude o Manipulación de Información)")
    public ResponseEntity<IncidenteResponseDTO> registrarManual(
            @Valid @RequestBody IncidenteRegistroDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {
        String usuario = (userDetails != null) ? userDetails.getUsername() : "operador.ad";
        IncidenteResponseDTO creado = incidenteService.registrarIncidenteManual(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * {@code PATCH /api/v1/incidentes/{id}/estado}: transiciona el estado del incidente en su ciclo de vida normativo.
     *
     * El usuario de auditoría es el usuario autenticado; si no hay principal, se usa {@code operador.ad}.
     *
     * @param id identificador del incidente (variable de ruta)
     * @param dto nuevo estado, comentario técnico y fecha de solución opcional; se valida con {@code @Valid}
     * @param userDetails usuario autenticado inyectado por Spring Security (puede ser {@code null})
     * @return HTTP 200 con el {@link IncidenteResponseDTO} actualizado; HTTP 400 por validación, HTTP 404 si el incidente no existe
     *         y HTTP 409 si el servicio rechaza la transición por estado ilegal
     */
    @PatchMapping("/{id}/estado")
    @Operation(summary = "Transicionar estado del incidente en el ciclo de vida normativo")
    public ResponseEntity<IncidenteResponseDTO> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {
        String usuario = (userDetails != null) ? userDetails.getUsername() : "operador.ad";
        IncidenteResponseDTO actualizado = incidenteService.cambiarEstado(id, dto, usuario);
        return ResponseEntity.ok(actualizado);
    }

    /**
     * {@code GET /api/v1/incidentes/{id}/trazabilidad}: obtiene la bitácora de historial de estados del incidente.
     *
     * @param id identificador del incidente (variable de ruta)
     * @return HTTP 200 con la lista de {@link HistorialEstado}
     */
    @GetMapping("/{id}/trazabilidad")
    @Operation(summary = "Obtener la bitácora inmutable de historial de estados del incidente")
    public ResponseEntity<List<HistorialEstado>> obtenerTrazabilidad(@PathVariable Long id) {
        return ResponseEntity.ok(incidenteService.obtenerTrazabilidad(id));
    }
}
