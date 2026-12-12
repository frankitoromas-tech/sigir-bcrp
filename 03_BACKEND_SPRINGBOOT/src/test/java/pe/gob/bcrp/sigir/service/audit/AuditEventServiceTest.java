package pe.gob.bcrp.sigir.service.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import pe.gob.bcrp.sigir.domain.entity.AuditEvent;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.repository.AuditEventRepository;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditEventServiceTest {

    @Mock
    private AuditEventRepository repository;

    private AuditEventService service;

    @BeforeEach
    void setUp() {
        service = new AuditEventService(repository, new ObjectMapper());
    }

    @Test
    void registrarSerializesAndPersistsAllSuppliedFields() {
        service.registrar(
                AuditEventType.LOGIN_SUCCESS,
                AuditEventOutcome.SUCCESS,
                new AuditActor("admin@example.test", "ADMIN"),
                "INCIDENT",
                "INC-1",
                "192.0.2.1",
                Map.of("ticket", "INC-1"));

        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).saveAndFlush(eventCaptor.capture());
        AuditEvent event = eventCaptor.getValue();
        assertAll(
                () -> assertEquals(AuditEventType.LOGIN_SUCCESS, event.getEventType()),
                () -> assertEquals(AuditEventOutcome.SUCCESS, event.getOutcome()),
                () -> assertEquals("admin@example.test", event.getActorIdentifier()),
                () -> assertEquals("ADMIN", event.getActorRole()),
                () -> assertEquals("INCIDENT", event.getResourceType()),
                () -> assertEquals("INC-1", event.getResourceId()),
                () -> assertEquals("192.0.2.1", event.getSourceIp()),
                () -> assertEquals("{\"ticket\":\"INC-1\"}", event.getDetails()),
                () -> assertNotNull(event.getOccurredAt()));
    }

    @Test
    void registrarRejectsForbiddenKeysInsideNestedMetadataBeforePersistence() {
        assertThrows(IllegalArgumentException.class, () -> service.registrar(
                AuditEventType.INCIDENT_CREATED,
                AuditEventOutcome.SUCCESS,
                new AuditActor("admin@example.test", "ADMIN"),
                "INCIDENT",
                "INC-1",
                null,
                Map.of("safe", Map.of("ToKeN", "dummy"))));

        verifyNoInteractions(repository);
    }

    @Test
    void registrarRejectsSourceIpForNonAuthenticationEventsBeforePersistence() {
        assertThrows(IllegalArgumentException.class, () -> service.registrar(
                AuditEventType.INCIDENT_CREATED,
                AuditEventOutcome.SUCCESS,
                new AuditActor("admin@example.test", "ADMIN"),
                "INCIDENT",
                "INC-1",
                "192.0.2.1",
                Map.of()));

        verifyNoInteractions(repository);
    }

    @Test
    void registrarRejectsBlankActorIdentifierBeforePersistence() {
        assertThrows(IllegalArgumentException.class, () -> service.registrar(
                AuditEventType.INCIDENT_CREATED,
                AuditEventOutcome.SUCCESS,
                new AuditActor(" ", "ADMIN"),
                "INCIDENT",
                "INC-1",
                null,
                Map.of()));

        verifyNoInteractions(repository);
    }

    @Test
    void registrarPropagatesRepositoryFailures() {
        RuntimeException repositoryFailure = new RuntimeException("database unavailable");
        when(repository.saveAndFlush(any(AuditEvent.class))).thenThrow(repositoryFailure);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> service.registrar(
                AuditEventType.INCIDENT_CREATED,
                AuditEventOutcome.SUCCESS,
                new AuditActor("admin@example.test", "ADMIN"),
                "INCIDENT",
                "INC-1",
                null,
                Map.of()));

        assertSame(repositoryFailure, thrown);
    }

    @Test
    void registrarWrapsJacksonSerializationFailures() throws Exception {
        ObjectMapper failingMapper = mock(ObjectMapper.class);
        JsonProcessingException serializationFailure = new JsonProcessingException("cannot serialize") {
        };
        when(failingMapper.writeValueAsString(Map.of())).thenThrow(serializationFailure);
        service = new AuditEventService(repository, failingMapper);

        AuditEventPersistenceException thrown = assertThrows(AuditEventPersistenceException.class,
                () -> service.registrar(
                        AuditEventType.INCIDENT_CREATED,
                        AuditEventOutcome.SUCCESS,
                        new AuditActor("admin@example.test", "ADMIN"),
                        "INCIDENT",
                        "INC-1",
                        null,
                        Map.of()));

        assertSame(serializationFailure, thrown.getCause());
        verifyNoInteractions(repository);
    }

    @Test
    void buscarFailsExplicitlyWhenStoredDetailsAreMalformed() {
        AuditEvent event = new AuditEvent(
                AuditEventType.LOGIN_SUCCESS,
                AuditEventOutcome.SUCCESS,
                "admin@example.test",
                "ADMIN",
                "USER",
                "1",
                null,
                "{malformed");
        when(repository.findByFilter(any(), any()))
                .thenReturn(new PageImpl<>(List.of(event)));

        assertThrows(AuditEventPersistenceException.class, () -> service.buscar(
                new AuditEventFilter(null, null, null, null, null),
                PageRequest.of(0, 50)));
    }
}
