package pe.gob.bcrp.sigir.web.dto.auditoria;

import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;

import java.time.Instant;
import java.util.Map;

public record AuditEventResponse(
        Long id,
        Instant occurredAt,
        AuditEventType eventType,
        AuditEventOutcome outcome,
        String actorIdentifier,
        String actorRole,
        String resourceType,
        String resourceId,
        String sourceIp,
        Map<String, Object> details) {
}
