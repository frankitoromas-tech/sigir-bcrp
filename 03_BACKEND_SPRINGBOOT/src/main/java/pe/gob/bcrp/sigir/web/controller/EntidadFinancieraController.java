package pe.gob.bcrp.sigir.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.service.EntidadFinancieraService;
import pe.gob.bcrp.sigir.web.dto.EntidadSaludDTO;

import java.util.List;

/**
 * Controlador REST del catálogo de entidades financieras (bancos, billeteras y switches).
 *
 * <p>Base: {@code /api/v1/entidades}. Los errores de negocio se traducen a RFC 7807 mediante
 * {@link pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler}.</p>
 */
@RestController
@RequestMapping("/api/v1/entidades")
@Tag(name = "Entidades Financieras", description = "Catálogo de bancos, billeteras y switches del sistema de pagos")
public class EntidadFinancieraController {

    private final EntidadFinancieraService entidadService;

    /**
     * Construye el controlador con su servicio de dominio.
     *
     * @param entidadService servicio que gestiona las entidades financieras
     */
    public EntidadFinancieraController(EntidadFinancieraService entidadService) {
        this.entidadService = entidadService;
    }

    /**
     * {@code GET /api/v1/entidades}: lista todas las entidades financieras registradas.
     *
     * @return HTTP 200 con la lista de entidades en JSON
     */
    @GetMapping
    @Operation(summary = "Listar todas las entidades financieras registradas")
    public ResponseEntity<List<EntidadFinanciera>> listarTodas() {
        return ResponseEntity.ok(entidadService.listarTodas());
    }

    /**
     * {@code GET /api/v1/entidades/salud}: obtiene el estado de salud y los semáforos de telemetría de las entidades.
     *
     * @return HTTP 200 con la lista de {@link EntidadSaludDTO}
     */
    @GetMapping("/salud")
    @Operation(summary = "Obtener el estado de salud y semáforos de telemetría en tiempo real")
    public ResponseEntity<List<EntidadSaludDTO>> obtenerSalud() {
        return ResponseEntity.ok(entidadService.obtenerMonitoreoSalud());
    }

    /**
     * {@code GET /api/v1/entidades/{id}}: obtiene una entidad por su identificador.
     *
     * @param id identificador de la entidad (variable de ruta)
     * @return HTTP 200 con la entidad encontrada; si no existe, el servicio lanza la excepción de entidad no encontrada y el
     *         manejador global responde HTTP 404 (RFC 7807)
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtener entidad por ID")
    public ResponseEntity<EntidadFinanciera> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(entidadService.obtenerPorId(id));
    }

    /**
     * {@code POST /api/v1/entidades}: registra una nueva entidad financiera.
     *
     * @param entidad entidad recibida en el cuerpo JSON; se valida con {@code @Valid}
     * @return HTTP 201 (Created) con la entidad persistida; HTTP 400 si el cuerpo no supera la validación
     */
    @PostMapping
    @Operation(summary = "Registrar una nueva entidad financiera en el sistema")
    public ResponseEntity<EntidadFinanciera> crear(@Valid @RequestBody EntidadFinanciera entidad) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entidadService.guardar(entidad));
    }
}
