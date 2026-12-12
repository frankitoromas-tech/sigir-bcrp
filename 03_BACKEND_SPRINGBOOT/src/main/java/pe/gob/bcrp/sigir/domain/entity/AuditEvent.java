package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import pe.gob.bcrp.sigir.domain.enums.AuditEventOutcome;
import pe.gob.bcrp.sigir.domain.enums.AuditEventType;

import java.time.Instant;

@Entity
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40, updatable = false)
    private AuditEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 16, updatable = false)
    private AuditEventOutcome outcome;

    @Column(name = "actor_identifier", nullable = false, length = 254, updatable = false)
    private String actorIdentifier;

    @Column(name = "actor_role", length = 40, updatable = false)
    private String actorRole;

    @Column(name = "resource_type", length = 80, updatable = false)
    private String resourceType;

    @Column(name = "resource_id", length = 120, updatable = false)
    private String resourceId;

    @Column(name = "source_ip", length = 45, updatable = false)
    private String sourceIp;

    @Column(name = "details", nullable = false, columnDefinition = "TEXT", updatable = false)
    private String details;

    protected AuditEvent() {
    }

    public AuditEvent(AuditEventType eventType, AuditEventOutcome outcome, String actorIdentifier,
                      String actorRole, String resourceType, String resourceId, String sourceIp, String details) {
        this.occurredAt = Instant.now();
        this.eventType = eventType;
        this.outcome = outcome;
        this.actorIdentifier = actorIdentifier;
        this.actorRole = actorRole;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.sourceIp = sourceIp;
        this.details = details;
    }

    @PrePersist
    void prePersist() {
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public AuditEventType getEventType() {
        return eventType;
    }

    public AuditEventOutcome getOutcome() {
        return outcome;
    }

    public String getActorIdentifier() {
        return actorIdentifier;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public String getDetails() {
        return details;
    }
}
