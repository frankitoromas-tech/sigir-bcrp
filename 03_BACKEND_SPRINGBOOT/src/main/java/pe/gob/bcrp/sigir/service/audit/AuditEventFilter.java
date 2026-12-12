package pe.gob.bcrp.sigir.service.audit;

import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;

import java.time.Instant;

public record AuditEventFilter(
        Instant desde,
        Instant hasta,
        String actor,
        AuditEventType tipo,
        AuditEventOutcome resultado) {
}
