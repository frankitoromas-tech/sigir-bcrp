package pe.gob.bcrp.sigir.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pe.gob.bcrp.sigir.domain.entity.AuditEvent;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.repository.AuditEventRepository;
import pe.gob.bcrp.sigir.service.audit.AuditEventFilter;
import pe.gob.bcrp.sigir.service.audit.AuditEventService;
import pe.gob.bcrp.sigir.web.dto.auditoria.AuditEventResponse;
import pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuditoriaControllerTest {

    private final AuditEventService service = mock(AuditEventService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        when(service.buscar(any(), any())).thenAnswer(invocation -> emptyPage(invocation.getArgument(1)));
        mockMvc = MockMvcBuilders.standaloneSetup(new AuditoriaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void defaultsToPageZeroAndFiftyWithOccurredAtDescending() throws Exception {
        mockMvc.perform(get("/api/v1/auditoria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(50));

        Pageable pageable = capturedPageable();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(50);
        assertThat(pageable.getSort()).containsExactly(
                Sort.Order.desc("occurredAt"));
    }

    @Test
    void acceptsMaximumPageSizeAndIgnoresRequestedSort() throws Exception {
        mockMvc.perform(get("/api/v1/auditoria")
                        .param("page", "2")
                        .param("size", "100")
                        .param("sort", "actorIdentifier,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(100));

        Pageable pageable = capturedPageable();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(100);
        assertThat(pageable.getSort()).containsExactly(
                Sort.Order.desc("occurredAt"));
    }

    @Test
    void passesDateActorTypeAndOutcomeFiltersToService() throws Exception {
        Instant desde = Instant.parse("2026-01-01T00:00:00Z");
        Instant hasta = Instant.parse("2026-01-31T23:59:59Z");

        mockMvc.perform(get("/api/v1/auditoria")
                        .param("desde", desde.toString())
                        .param("hasta", hasta.toString())
                        .param("actor", "auditor@example.com")
                        .param("tipo", "LOGIN_FAILURE")
                        .param("resultado", "FAILURE"))
                .andExpect(status().isOk());

        assertThat(capturedFilter()).isEqualTo(new AuditEventFilter(
                desde, hasta, "auditor@example.com",
                AuditEventType.LOGIN_FAILURE, AuditEventOutcome.FAILURE));
    }

    @Test
    void rejectsInvalidPagingBoundsAndReversedDateRange() throws Exception {
        mockMvc.perform(get("/api/v1/auditoria").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auditoria").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auditoria").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auditoria")
                        .param("desde", "2026-02-01T00:00:00Z")
                        .param("hasta", "2026-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void returnsOnlyExplicitEventFieldsAndAllowlistedDetails() throws Exception {
        AuditEventRepository repository = mock(AuditEventRepository.class);
        Pageable pageable = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "occurredAt"));
        AuditEvent event = new AuditEvent(
                AuditEventType.LOGIN_SUCCESS,
                AuditEventOutcome.SUCCESS,
                "auditor@example.com",
                "AUDITOR",
                "USER",
                "12",
                "192.0.2.10",
                """
                        {"email":"created@example.com","role":"OPERADOR","password":"do-not-return",
                         "passwordHash":"hash-do-not-return","sessionToken":"token-do-not-return",
                         "authorization":"auth-do-not-return","unexpected":"unapproved"}
                        """);
        when(repository.findByFilter(any(), any()))
                .thenReturn(new PageImpl<>(List.of(event), pageable, 1));
        AuditEventService safeService = new AuditEventService(repository, objectMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuditoriaController(safeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        var result = mockMvc.perform(get("/api/v1/auditoria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventType").value("LOGIN_SUCCESS"))
                .andExpect(jsonPath("$.content[0].actorIdentifier").value("auditor@example.com"))
                .andExpect(jsonPath("$.content[0].details.email").value("created@example.com"))
                .andExpect(jsonPath("$.content[0].details.role").value("OPERADOR"))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].sessionToken").doesNotExist())
                .andExpect(jsonPath("$.content[0].details.password").doesNotExist())
                .andExpect(jsonPath("$.content[0].details.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].details.sessionToken").doesNotExist())
                .andExpect(jsonPath("$.content[0].details.authorization").doesNotExist())
                .andExpect(jsonPath("$.content[0].details.unexpected").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.get("content").get(0).properties())
                .extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder(
                        "id", "occurredAt", "eventType", "outcome", "actorIdentifier",
                        "actorRole", "resourceType", "resourceId", "sourceIp", "details");
        String serialized = result.getResponse().getContentAsString();
        assertThat(serialized).doesNotContain("do-not-return", "hash-do-not-return", "token-do-not-return");
    }

    private Pageable capturedPageable() {
        var captor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(service, atLeastOnce()).buscar(any(), captor.capture());
        return captor.getValue();
    }

    private AuditEventFilter capturedFilter() {
        var captor = org.mockito.ArgumentCaptor.forClass(AuditEventFilter.class);
        verify(service).buscar(captor.capture(), any());
        return captor.getValue();
    }

    private static Page<AuditEventResponse> emptyPage(Pageable pageable) {
        return new PageImpl<>(List.of(), pageable, 0);
    }
}
