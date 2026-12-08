package pe.gob.bcrp.sigir.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.Severidad;
import pe.gob.bcrp.sigir.repository.CategoriaIncidenteRepository;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.HistorialEstadoRepository;
import pe.gob.bcrp.sigir.repository.IncidenteRepository;
import pe.gob.bcrp.sigir.web.dto.IncidenteRegistroDTO;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integración de seguridad (Issue #4) sobre el contexto Spring completo:
 * cadena de filtros de Spring Security, controladores reales, servicios reales y
 * base de datos H2 en memoria (modo PostgreSQL).
 *
 * <p>Cubre: rechazo {@code 401} sin credenciales, control de roles {@code 403},
 * endpoints públicos de Actuator, respuestas de error RFC 7807 y la inmunidad del
 * registro de incidentes frente a cargas de inyección SQL y XSS.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "management.health.ldap.enabled=false",
        "sigir.telemetria.habilitada=false"
})
@DisplayName("Seguridad de la API REST SIGIR (Spring Security + RBAC + RFC 7807)")
class SecurityIntegrationTest {

    private static final String PASSWORD_RESPALDO = "Bcrp2026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntidadFinancieraRepository entidadRepository;

    @Autowired
    private CategoriaIncidenteRepository categoriaRepository;

    @Autowired
    private IncidenteRepository incidenteRepository;

    @Autowired
    private HistorialEstadoRepository historialRepository;

    @Nested
    @DisplayName("Autenticación (401 Unauthorized)")
    class Autenticacion {

        @ParameterizedTest(name = "GET {0} sin credenciales -> 401")
        @ValueSource(strings = {
                "/api/v1/incidentes",
                "/api/v1/incidentes/activos",
                "/api/v1/reportes",
                "/api/v1/reportes/kpis",
                "/api/v1/entidades"
        })
        void rechazaSinCredenciales(String ruta) throws Exception {
            mockMvc.perform(get(ruta))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", startsWith("Basic")));
        }

        @Test
        @DisplayName("POST /api/v1/reportes/generar-sft sin credenciales -> 401")
        void rechazaGeneracionSftSinCredenciales() throws Exception {
            mockMvc.perform(post("/api/v1/reportes/generar-sft"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Credenciales con contraseña incorrecta -> 401")
        void rechazaPasswordIncorrecto() throws Exception {
            mockMvc.perform(get("/api/v1/incidentes").with(httpBasic("operador.noc", "clave-incorrecta")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Usuario inexistente -> 401 (sin revelar si la cuenta existe)")
        void rechazaUsuarioInexistente() throws Exception {
            mockMvc.perform(get("/api/v1/incidentes").with(httpBasic("intruso", PASSWORD_RESPALDO)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 se entrega como ProblemDetail RFC 7807 con metadatos BCRP")
        void respuesta401EsProblemDetail() throws Exception {
            mockMvc.perform(get("/api/v1/incidentes"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.title").exists())
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/unauthorized"))
                    .andExpect(jsonPath("$.instance").value("/api/v1/incidentes"))
                    .andExpect(jsonPath("$.normativa").value("Circular BCRP N° 0014-2023"));
        }

        @Test
        @DisplayName("Usuarios de respaldo autenticados por HTTP Basic (BCrypt) acceden a la API")
        void usuariosDeRespaldoAutenticanConHttpBasic() throws Exception {
            for (String usuario : List.of("operador.noc", "supervisor.bcrp", "admin.ti")) {
                mockMvc.perform(get("/api/v1/entidades").with(httpBasic(usuario, PASSWORD_RESPALDO)))
                        .andExpect(status().isOk());
            }
        }
    }

    @Nested
    @DisplayName("Autorización por rol (RBAC / 403 Forbidden)")
    class Autorizacion {

        @ParameterizedTest(name = "Rol {0} accede a /api/v1/incidentes")
        @ValueSource(strings = {"OPERADOR", "SUPERVISOR", "ADMIN"})
        void rolesOperativosAcceden(String rol) throws Exception {
            mockMvc.perform(get("/api/v1/incidentes").with(
                            org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                    .user("usuario.prueba").roles(rol)))
                    .andExpect(status().isOk());
        }

        @Test
        @WithMockUser(username = "auditor.externo", roles = "AUDITOR")
        @DisplayName("Rol no autorizado (AUDITOR) -> 403 en incidentes, reportes y entidades")
        void rolNoAutorizadoRecibe403() throws Exception {
            for (String ruta : List.of("/api/v1/incidentes", "/api/v1/reportes", "/api/v1/entidades")) {
                mockMvc.perform(get(ruta)).andExpect(status().isForbidden());
            }
        }

        @Test
        @WithMockUser(username = "auditor.externo", roles = "AUDITOR")
        @DisplayName("403 se entrega como ProblemDetail RFC 7807 con metadatos BCRP")
        void respuesta403EsProblemDetail() throws Exception {
            mockMvc.perform(get("/api/v1/reportes"))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/forbidden"))
                    .andExpect(jsonPath("$.instance").value("/api/v1/reportes"))
                    .andExpect(jsonPath("$.sistema").value("SIGIR - Switch CCE"));
        }

        @Test
        @WithMockUser(username = "usuario.sin.rol", roles = {})
        @DisplayName("Usuario autenticado sin roles -> 403")
        void usuarioSinRolesRecibe403() throws Exception {
            mockMvc.perform(get("/api/v1/incidentes")).andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Endpoints públicos")
    class EndpointsPublicos {

        @Test
        @DisplayName("/actuator/health es público y reporta UP")
        void actuatorHealthPublico() throws Exception {
            mockMvc.perform(get("/actuator/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }

        @Test
        @DisplayName("Especificación OpenAPI /v3/api-docs es pública")
        void openApiPublico() throws Exception {
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/api/v1/incidentes")));
        }
    }

    @Nested
    @DisplayName("Validación de payload e inmunidad ante inyección (SQLi / XSS)")
    @WithMockUser(username = "operador.noc", roles = "OPERADOR")
    class InmunidadInyeccion {

        private EntidadFinanciera entidad;

        @BeforeEach
        void prepararDatos() {
            historialRepository.deleteAll();
            incidenteRepository.deleteAll();
            entidadRepository.deleteAll();
            categoriaRepository.deleteAll();

            entidad = entidadRepository.save(EntidadFinanciera.builder()
                    .codigoBcrp("002")
                    .razonSocial("Banco de Crédito del Perú")
                    .nombreComercial("BCP (Yape)")
                    .canalInteroperable("BILLETERA_MOVIL")
                    .urlHealthcheck("https://yape.example/health")
                    .activo(true)
                    .build());

            categoriaRepository.save(CategoriaIncidente.builder()
                    .codigoNormativo("FRAUDE_FIN")
                    .nombre("Fraude Financiero")
                    .descripcion("Transacciones no autorizadas")
                    .esDeteccionAutomatica(false)
                    .build());
        }

        private IncidenteRegistroDTO payload(String categoria, String servicio, String descripcion) {
            return IncidenteRegistroDTO.builder()
                    .idEntidad(entidad.getIdEntidad())
                    .codigoCategoria(categoria)
                    .severidad(Severidad.ALTA)
                    .fechaHoraInicio(LocalDateTime.now().minusMinutes(5))
                    .servicioAfectado(servicio)
                    .descripcionDetallada(descripcion)
                    .impactoEstimadoUsuarios(10)
                    .build();
        }

        @Test
        @DisplayName("Payload sin campos obligatorios -> 400 ProblemDetail con invalidParams")
        void payloadInvalidoDevuelveProblemDetail() throws Exception {
            mockMvc.perform(post("/api/v1/incidentes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/validation-error"))
                    .andExpect(jsonPath("$.invalidParams.idEntidad").exists())
                    .andExpect(jsonPath("$.invalidParams.codigoCategoria").exists())
                    .andExpect(jsonPath("$.invalidParams.descripcionDetallada").exists());
        }

        @ParameterizedTest(name = "Categoría con SQLi [{0}] -> 400 sin evadir el filtro")
        @ValueSource(strings = {
                "FRAUDE_FIN' OR '1'='1",
                "FRAUDE_FIN'; DROP TABLE incidentes; --",
                "' UNION SELECT codigo_normativo FROM categorias_incidente --"
        })
        void categoriaConInyeccionSqlEsRechazada(String categoriaMaliciosa) throws Exception {
            mockMvc.perform(post("/api/v1/incidentes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    payload(categoriaMaliciosa, "Transferencias Yape", "Prueba de inyección"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value(containsString("Categoría no válida")));

            assertThat(incidenteRepository.count())
                    .as("Ningún incidente debe registrarse con una categoría manipulada")
                    .isZero();
            assertThat(categoriaRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("Texto con SQLi y XSS se almacena como dato literal, sin ejecutarse")
        void textoMaliciosoSeTrataComoDato() throws Exception {
            String sqli = "Caída'; DROP TABLE incidentes; --";
            String xss = "<script>alert('xss')</script><img src=x onerror=alert(1)>";

            String respuesta = mockMvc.perform(post("/api/v1/incidentes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload("FRAUDE_FIN", sqli, xss))))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

            // La respuesta es JSON estructurado: el script es un valor de texto, no HTML ejecutable.
            Map<?, ?> json = objectMapper.readValue(respuesta, Map.class);
            assertThat(json.get("servicioAfectado")).isEqualTo(sqli);
            assertThat(json.get("descripcionDetallada")).isEqualTo(xss);

            // La tabla sigue existiendo y el valor se persistió literalmente (consulta parametrizada).
            List<Incidente> guardados = incidenteRepository.findAll();
            assertThat(guardados).hasSize(1);
            assertThat(guardados.get(0).getServicioAfectado()).isEqualTo(sqli);
            assertThat(guardados.get(0).getDescripcionDetallada()).isEqualTo(xss);
        }

        @Test
        @DisplayName("Path variable no numérica (/incidentes/1 OR 1=1) no llega a la capa de datos")
        void pathVariableNoNumericaEsRechazada() throws Exception {
            mockMvc.perform(get("/api/v1/incidentes/1 OR 1=1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/malformed-request"))
                    .andExpect(jsonPath("$.detail").value(containsString("'id'")));
        }

        @Test
        @DisplayName("Fecha con SQLi en filtros de reportes -> 400 (antes respondía 500)")
        void fechaMalFormadaEnReportesEsRechazada() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/kpis")
                            .param("desde", "2026-01-01' OR '1'='1")
                            .param("hasta", "2026-12-31T23:59:59"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/malformed-request"));
        }

        @Test
        @DisplayName("JSON mal formado -> 400 ProblemDetail (antes respondía 500)")
        void jsonMalFormadoEsRechazado() throws Exception {
            mockMvc.perform(post("/api/v1/incidentes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idEntidad\": \"uno\", "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.type").value("https://sigir.bcrp.gob.pe/errors/malformed-request"));
            assertThat(incidenteRepository.count()).isZero();
        }
    }
}
