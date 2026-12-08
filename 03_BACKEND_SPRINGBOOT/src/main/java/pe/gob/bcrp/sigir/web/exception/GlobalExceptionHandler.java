package pe.gob.bcrp.sigir.web.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manejador global de excepciones estandarizado bajo RFC 7807 (ProblemDetail de Spring Boot 3).
 * Enriquece las respuestas de error con metadatos de trazabilidad regulatoria BCRP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Referencia normativa incluida en la propiedad {@code normativa} de cada respuesta de error.
     */
    private static final String NORMATIVA_BCRP = "Circular BCRP N° 0014-2023";
    /**
     * Nombre del sistema incluido en la propiedad {@code sistema} de cada respuesta de error.
     */
    private static final String SISTEMA_SIGIR = "SIGIR - Switch CCE";

    /**
     * Maneja {@link IllegalArgumentException} (argumento inválido o regla de negocio rechazada).
     *
     * @param ex excepción capturada; su mensaje se usa como detalle
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 400 (Bad Request) y tipo {@code .../errors/bad-request}
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Solicitud Inválida o Regla de Negocio Rechazada");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/bad-request"));
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Maneja {@link IllegalStateException} (conflicto en la máquina de estados o incidente activo).
     *
     * @param ex excepción capturada; su mensaje se usa como detalle
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 409 (Conflict) y tipo {@code .../errors/state-conflict}
     */
    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Conflicto en Máquina de Estados o Incidente Activo");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/state-conflict"));
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Maneja {@link EntityNotFoundException} (recurso inexistente).
     *
     * @param ex excepción capturada; su mensaje se usa como detalle
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 404 (Not Found) y tipo {@code .../errors/not-found}
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleEntityNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Recurso Regulatorio No Encontrado");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/not-found"));
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Maneja entradas mal formadas que no llegan a la lógica de negocio: un parámetro de ruta o
     * consulta con tipo incorrecto (por ejemplo {@code /incidentes/abc}), un cuerpo JSON ilegible
     * o una fecha que no cumple ISO-8601.
     *
     * <p>Sin este manejador estas excepciones caían en el genérico y respondían HTTP 500. El detalle
     * no repite el valor recibido para no reflejar entradas del cliente en la respuesta.</p>
     *
     * @param ex excepción de conversión o lectura capturada
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 400 (Bad Request) y tipo {@code .../errors/malformed-request}
     */
    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            DateTimeParseException.class
    })
    public ProblemDetail handleMalformedRequest(Exception ex, HttpServletRequest request) {
        String detalle;
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            detalle = "El parámetro '" + mismatch.getName() + "' tiene un formato inválido.";
        } else if (ex instanceof DateTimeParseException) {
            detalle = "La fecha enviada no cumple el formato ISO-8601 (yyyy-MM-ddTHH:mm:ss).";
        } else {
            detalle = "El cuerpo de la solicitud no es un JSON válido o contiene tipos incorrectos.";
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problem.setTitle("Solicitud Mal Formada");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/malformed-request"));
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Maneja {@link MethodArgumentNotValidException} (falla de Bean Validation en el cuerpo de la petición).
     *
     * Añade la propiedad {@code invalidParams}, un mapa campo-mensaje; si un campo tiene varios errores se conserva el primero.
     *
     * @param ex excepción capturada, de la que se extraen los errores por campo
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 400 (Bad Request) y tipo {@code .../errors/validation-error}
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationExceptions(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los campos obligatorios del payload regulatorio."
        );
        problem.setTitle("Error de Validación de Datos de Entrada");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/validation-error"));

        Map<String, String> invalidParams = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Valor inválido",
                        (msg1, msg2) -> msg1
                ));
        problem.setProperty("invalidParams", invalidParams);
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Maneja cualquier {@link Exception} no contemplada por los demás manejadores.
     *
     * Responde siempre con un mensaje genérico: el detalle de la excepción (clases, SQL, rutas
     * internas) se registra en el log con el identificador de correlación y nunca se envía al cliente.
     *
     * @param ex excepción capturada
     * @param request petición HTTP en curso, usada para el campo {@code instance}
     * @return {@link ProblemDetail} con HTTP 500 (Internal Server Error) y tipo {@code .../errors/internal-server-error}
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneralException(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {}", request != null ? request.getRequestURI() : "-", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno no controlado en el servidor SIGIR. Consulte al equipo NOC con el identificador de correlación."
        );
        problem.setTitle("Error Interno del Sistema de Gestión de Incidentes");
        problem.setType(URI.create("https://sigir.bcrp.gob.pe/errors/internal-server-error"));
        enriquecerMetadatosNormativos(problem, request);
        return problem;
    }

    /**
     * Añade al {@link ProblemDetail} los metadatos regulatorios comunes.
     *
     * Establece las propiedades {@code normativa}, {@code sistema} y {@code timestamp} (instante UTC en ISO-8601) y,
     * si la petición y su URI no son {@code null}, el campo {@code instance}.
     *
     * @param problem detalle de problema a enriquecer (se modifica in situ)
     * @param request petición HTTP en curso; puede ser {@code null}
     */
    private void enriquecerMetadatosNormativos(ProblemDetail problem, HttpServletRequest request) {
        problem.setProperty("normativa", NORMATIVA_BCRP);
        problem.setProperty("sistema", SISTEMA_SIGIR);
        problem.setProperty("timestamp", Instant.now().toString());
        if (request != null && request.getRequestURI() != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
    }
}
