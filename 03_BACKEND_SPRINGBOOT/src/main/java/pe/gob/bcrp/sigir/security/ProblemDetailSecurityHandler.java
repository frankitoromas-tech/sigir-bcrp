package pe.gob.bcrp.sigir.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Traduce los rechazos de Spring Security a respuestas RFC 7807 ({@link ProblemDetail}),
 * con los mismos metadatos normativos que
 * {@link pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler}.
 *
 * <p>Los errores de autenticación y autorización ocurren en la cadena de filtros, antes de
 * llegar a los controladores, por lo que el {@code @RestControllerAdvice} no los intercepta.
 * Esta clase cubre ese tramo:</p>
 * <ul>
 *   <li>{@code 401 Unauthorized}: credenciales ausentes o inválidas. Conserva la cabecera
 *       {@code WWW-Authenticate: Basic} exigida por HTTP Basic.</li>
 *   <li>{@code 403 Forbidden}: usuario autenticado sin un rol permitido para el recurso.</li>
 * </ul>
 * El detalle es genérico a propósito: no revela si el usuario existe ni qué rol falta.
 */
@Component
public class ProblemDetailSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String NORMATIVA_BCRP = "Circular BCRP N° 0014-2023";
    static final String SISTEMA_SIGIR = "SIGIR - Switch CCE";
    static final String REALM = "SIGIR - BCRP";

    private final ObjectMapper objectMapper;

    /**
     * Crea el manejador usando el {@link ObjectMapper} de Spring Boot, que ya registra el
     * mixin de serialización de {@link ProblemDetail}.
     *
     * @param objectMapper serializador JSON de la aplicación
     */
    public ProblemDetailSecurityHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Responde {@code 401} cuando la petición no trae credenciales válidas.
     *
     * @param request       petición rechazada
     * @param response      respuesta donde se escribe el {@link ProblemDetail}
     * @param authException causa del rechazo (no se expone al cliente)
     * @throws IOException si falla la escritura del cuerpo
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"" + REALM + "\"");
        escribir(request, response, HttpStatus.UNAUTHORIZED,
                "Autenticación Requerida",
                "Se requieren credenciales institucionales válidas para acceder a este recurso.",
                "https://sigir.bcrp.gob.pe/errors/unauthorized");
    }

    /**
     * Responde {@code 403} cuando el usuario autenticado no tiene un rol autorizado.
     *
     * @param request               petición rechazada
     * @param response              respuesta donde se escribe el {@link ProblemDetail}
     * @param accessDeniedException causa del rechazo (no se expone al cliente)
     * @throws IOException si falla la escritura del cuerpo
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        escribir(request, response, HttpStatus.FORBIDDEN,
                "Acceso Denegado por Control de Roles",
                "El perfil autenticado no tiene permisos para operar este recurso regulatorio.",
                "https://sigir.bcrp.gob.pe/errors/forbidden");
    }

    private void escribir(HttpServletRequest request, HttpServletResponse response, HttpStatus status,
                          String titulo, String detalle, String tipo) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detalle);
        problem.setTitle(titulo);
        problem.setType(URI.create(tipo));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("normativa", NORMATIVA_BCRP);
        problem.setProperty("sistema", SISTEMA_SIGIR);
        problem.setProperty("timestamp", Instant.now().toString());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
