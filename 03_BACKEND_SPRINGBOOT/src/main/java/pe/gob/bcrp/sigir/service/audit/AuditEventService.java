package pe.gob.bcrp.sigir.service.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.AuditEvent;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;
import pe.gob.bcrp.sigir.repository.AuditEventRepository;
import pe.gob.bcrp.sigir.web.dto.auditoria.AuditEventResponse;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AuditEventService {

    private static final Set<String> FORBIDDEN_DETAIL_KEYS = Set.of(
            "password", "passwordhash", "token", "authorization", "secret", "body");
    private static final Set<AuditEventType> AUTHENTICATION_EVENTS = Set.of(
            AuditEventType.LOGIN_SUCCESS,
            AuditEventType.LOGIN_FAILURE,
            AuditEventType.LOGOUT,
            AuditEventType.USER_REGISTRATION_REQUESTED);
    private static final Set<String> EXPOSED_DETAIL_KEYS = Set.of(
            "email", "role", "ticket", "numeroEnvio", "totalRegistros");

    private final AuditEventRepository repository;
    private final ObjectMapper objectMapper;

    public AuditEventService(AuditEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void registrar(AuditEventType type, AuditEventOutcome outcome, AuditActor actor,
                          String resourceType, String resourceId, String sourceIp,
                          Map<String, Object> details) {
        if (type == null || outcome == null || actor == null) {
            throw new IllegalArgumentException("Audit event type, outcome, and actor are required");
        }
        if (actor.identifier() == null || actor.identifier().isBlank()) {
            throw new IllegalArgumentException("Audit actor identifier is required");
        }
        if (sourceIp != null && !AUTHENTICATION_EVENTS.contains(type)) {
            throw new IllegalArgumentException("Source IP is only allowed for authentication events");
        }

        String serializedDetails = serializeDetails(details == null ? Map.of() : details);
        repository.saveAndFlush(new AuditEvent(
                type,
                outcome,
                actor.identifier(),
                actor.role(),
                resourceType,
                resourceId,
                sourceIp,
                serializedDetails));
    }

    @Transactional(readOnly = true)
    public Page<AuditEventResponse> buscar(AuditEventFilter filter, Pageable pageable) {
        return repository.findByFilter(filter, pageable).map(this::toResponse);
    }

    private AuditEventResponse toResponse(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getOccurredAt(),
                event.getEventType(),
                event.getOutcome(),
                event.getActorIdentifier(),
                event.getActorRole(),
                event.getResourceType(),
                event.getResourceId(),
                event.getSourceIp(),
                safeDetails(event.getDetails()));
    }

    private Map<String, Object> safeDetails(String details) {
        try {
            JsonNode tree = objectMapper.readTree(details);
            if (tree == null || !tree.isObject()) {
                throw new AuditEventPersistenceException("Stored audit event details are not a JSON object", null);
            }
            Map<String, Object> safe = new LinkedHashMap<>();
            EXPOSED_DETAIL_KEYS.forEach(key -> {
                JsonNode value = tree.get(key);
                if (value != null && value.isValueNode() && !value.isNull()) {
                    safe.put(key, objectMapper.convertValue(value, Object.class));
                }
            });
            return Map.copyOf(safe);
        } catch (JsonProcessingException exception) {
            throw new AuditEventPersistenceException("Unable to read stored audit event details", exception);
        }
    }

    private String serializeDetails(Map<String, Object> details) {
        try {
            String json = objectMapper.writeValueAsString(details);
            JsonNode tree = objectMapper.readTree(json);
            rejectForbiddenKeys(tree);
            return json;
        } catch (JsonProcessingException exception) {
            throw new AuditEventPersistenceException("Unable to serialize audit event details", exception);
        }
    }

    private void rejectForbiddenKeys(JsonNode node) {
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (FORBIDDEN_DETAIL_KEYS.contains(field.getKey().toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException("Forbidden audit metadata key: " + field.getKey());
                }
                rejectForbiddenKeys(field.getValue());
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) {
                rejectForbiddenKeys(child);
            }
        }
    }
}
