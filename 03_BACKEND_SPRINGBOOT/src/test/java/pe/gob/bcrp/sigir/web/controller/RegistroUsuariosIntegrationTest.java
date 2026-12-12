package pe.gob.bcrp.sigir.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import pe.gob.bcrp.sigir.domain.entity.SolicitudUsuario;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.AuditEventRepository;
import pe.gob.bcrp.sigir.repository.SolicitudUsuarioRepository;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.security.UsuarioAppDetailsService;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sigir_registration_tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "SIGIR_BOOTSTRAP_ADMIN_EMAIL=registration-admin@example.test",
        "SIGIR_BOOTSTRAP_ADMIN_PASSWORD=integration-test-password"
})
@AutoConfigureMockMvc
class RegistroUsuariosIntegrationTest {

    private static final String PUBLICO = "/api/v1/auth/registration-requests";
    private static final String ADMIN = "/api/v1/admin/users/registration-requests";
    private static final String ADMIN_EMAIL = "registration-admin@example.test";
    private static final String PASSWORD = "test-only-password-2026";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private SolicitudUsuarioRepository solicitudes;
    @Autowired
    private UsuarioAppRepository usuarios;
    @Autowired
    private UsuarioAppDetailsService usuariosDetails;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuditEventRepository auditoria;

    @Test
    void pendingRequestAndExistingAccountReceiveSamePublicResponse() throws Exception {
        String email = "first-request@example.test";
        String payload = formulario(" FIRST-REQUEST@EXAMPLE.TEST ", " Usuario de ensayo ", PASSWORD);
        String nueva = mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String duplicada = mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String usada = mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(formulario(ADMIN_EMAIL, "Admin de ensayo", PASSWORD)))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        assertThat(nueva).isEqualTo(duplicada).isEqualTo(usada);
        assertThat(solicitudes.existsByEmail(ADMIN_EMAIL)).isFalse();
        SolicitudUsuario solicitud = pendiente(email);
        assertThat(solicitud.getNombre()).isEqualTo("Usuario de ensayo");
        assertThat(solicitud.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, solicitud.getPasswordHash())).isTrue();
        assertThatThrownBy(() -> usuariosDetails.loadUserByUsername(email))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThat(auditoria.findAll())
                .filteredOn(evento -> evento.getEventType() == AuditEventType.USER_REGISTRATION_REQUESTED
                        && email.equals(evento.getActorIdentifier()))
                .hasSize(2)
                .extracting(evento -> evento.getOutcome())
                .containsExactlyInAnyOrder(AuditEventOutcome.SUCCESS, AuditEventOutcome.FAILURE);
        assertThat(auditoria.findAll())
                .filteredOn(evento -> email.equals(evento.getActorIdentifier()))
                .allSatisfy(evento -> {
                    assertThat(evento.getSourceIp()).isEqualTo("127.0.0.1");
                    assertThat(evento.getDetails()).doesNotContain(PASSWORD, solicitud.getPasswordHash());
                });
    }

    @Test
    void rejectsInvalidInputAndRequiresCsrfForRegistration() throws Exception {
        String email = "invalid-request@example.test";
        mvc.perform(post(PUBLICO).contentType(MediaType.APPLICATION_JSON)
                        .content(formulario(email, "Sin token", PASSWORD)))
                .andExpect(status().isForbidden());

        for (String password : List.of("corta", "é".repeat(37))) {
            mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content(formulario(email, "Contraseña inválida", password)))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(formulario("email-inválido", " ", PASSWORD)))
                .andExpect(status().isBadRequest());
        assertThat(solicitudes.existsByEmail(email)).isFalse();
        mvc.perform(get(PUBLICO)).andExpect(status().isUnauthorized());
    }

    @Test
    void pendingRequestsRequireAdministrator() throws Exception {
        mvc.perform(get(ADMIN)).andExpect(status().isUnauthorized());
        for (String role : List.of("SUPERVISOR", "OPERADOR", "AUDITOR")) {
            mvc.perform(get(ADMIN).with(user("other@example.test").roles(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post(ADMIN + "/1/approve").with(user("other@example.test").roles(role)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"OPERADOR\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(post(ADMIN + "/1/reject").with(user("other@example.test").roles(role)).with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    @ParameterizedTest
    @EnumSource(RolUsuario.class)
    void administratorApprovesPendingRequestWithChosenRole(RolUsuario rol) throws Exception {
        String email = "approve-" + rol.name().toLowerCase(Locale.ROOT) + "@example.test";
        registrar(email);
        SolicitudUsuario solicitud = pendiente(email);
        long id = solicitud.getId();
        mvc.perform(get(ADMIN).with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email").value(hasItem(email)))
                .andExpect(jsonPath("$[*].passwordHash").isEmpty());

        mvc.perform(post(ADMIN + "/" + id + "/approve").with(user(ADMIN_EMAIL).roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsBytes(Map.of("rol", rol.name()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value(rol.name()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(solicitudes.findById(id)).isEmpty();
        assertThat(usuarios.findByEmail(email)).hasValueSatisfying(usuario -> {
            assertThat(usuario.getRol()).isEqualTo(rol);
            assertThat(usuario.isActivo()).isTrue();
            assertThat(usuario.isDebeCambiarPassword()).isFalse();
            assertThat(usuario.getCreadoPor()).isEqualTo(ADMIN_EMAIL);
            assertThat(passwordEncoder.matches(PASSWORD, usuario.getPasswordHash())).isTrue();
        });
        mvc.perform(post(ADMIN + "/" + id + "/approve").with(user(ADMIN_EMAIL).roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"OPERADOR\"}"))
                .andExpect(status().isNotFound());
        assertThat(auditoria.findAll())
                .filteredOn(evento -> evento.getEventType() == AuditEventType.USER_REGISTRATION_APPROVED
                        && Long.toString(id).equals(evento.getResourceId()))
                .singleElement()
                .satisfies(evento -> {
                    assertThat(evento.getActorIdentifier()).isEqualTo(ADMIN_EMAIL);
                    assertThat(evento.getActorRole()).isEqualTo("ADMIN");
                    assertThat(evento.getDetails()).contains(rol.name()).doesNotContain(PASSWORD);
                });
    }

    @Test
    void rejectionRemovesPendingRequestWithoutCreatingAccount() throws Exception {
        String email = "reject-request@example.test";
        registrar(email);
        long id = pendiente(email).getId();
        mvc.perform(post(ADMIN + "/" + id + "/reject").with(user(ADMIN_EMAIL).roles("ADMIN")).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(usuarios.existsByEmail(email)).isFalse();
        assertThat(solicitudes.findById(id)).isEmpty();
        assertThat(auditoria.findAll()).anySatisfy(evento -> {
            assertThat(evento.getEventType()).isEqualTo(AuditEventType.USER_REGISTRATION_REJECTED);
            assertThat(evento.getResourceId()).isEqualTo(Long.toString(id));
            assertThat(evento.getActorIdentifier()).isEqualTo(ADMIN_EMAIL);
        });
    }

    @Test
    void accountCreatedDuringReviewLeavesRequestPending() throws Exception {
        String email = "created-during-review@example.test";
        registrar(email);
        long id = pendiente(email).getId();
        mvc.perform(post("/api/v1/admin/users").with(user(ADMIN_EMAIL).roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsBytes(Map.of("email", email, "nombre", "Creada", "rol", "OPERADOR"))))
                .andExpect(status().isCreated());
        mvc.perform(post(ADMIN + "/" + id + "/approve").with(user(ADMIN_EMAIL).roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"OPERADOR\"}"))
                .andExpect(status().isConflict());
        assertThat(solicitudes.findById(id)).isPresent();
    }

    @Test
    void concurrentRequestsKeepOnePendingRecordAndRespondAccepted() throws Exception {
        String email = "concurrent-request@example.test";
        var executor = Executors.newFixedThreadPool(2);
        var listos = new CountDownLatch(2);
        try {
            var primera = executor.submit(() -> registrarAlMismoTiempo(email, listos));
            var segunda = executor.submit(() -> registrarAlMismoTiempo(email, listos));
            primera.get(10, TimeUnit.SECONDS);
            segunda.get(10, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
        assertThat(solicitudes.findAll())
                .filteredOn(solicitud -> email.equals(solicitud.getEmail()))
                .hasSize(1);
        assertThat(auditoria.findAll())
                .filteredOn(evento -> evento.getEventType() == AuditEventType.USER_REGISTRATION_REQUESTED
                        && email.equals(evento.getActorIdentifier()))
                .extracting(evento -> evento.getOutcome())
                .containsExactlyInAnyOrder(AuditEventOutcome.SUCCESS, AuditEventOutcome.FAILURE);
    }

    private Void registrarAlMismoTiempo(String email, CountDownLatch listos) throws Exception {
        listos.countDown();
        assertThat(listos.await(5, TimeUnit.SECONDS)).isTrue();
        registrar(email);
        return null;
    }

    private void registrar(String email) throws Exception {
        mvc.perform(post(PUBLICO).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(formulario(email, "Usuario de ensayo", PASSWORD)))
                .andExpect(status().isAccepted());
    }

    private SolicitudUsuario pendiente(String email) {
        return solicitudes.findAllByOrderBySolicitadoEnAscIdAsc().stream()
                .filter(solicitud -> email.equals(solicitud.getEmail()))
                .findFirst()
                .orElseThrow();
    }

    private String formulario(String email, String nombre, String password) throws Exception {
        return mapper.writeValueAsString(Map.of("email", email, "nombre", nombre, "password", password));
    }
}
