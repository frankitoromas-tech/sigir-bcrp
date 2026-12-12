CREATE TABLE audit_events (
    id BIGSERIAL PRIMARY KEY,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    event_type VARCHAR(40) NOT NULL,
    outcome VARCHAR(16) NOT NULL,
    actor_identifier VARCHAR(254) NOT NULL,
    actor_role VARCHAR(40),
    resource_type VARCHAR(80),
    resource_id VARCHAR(120),
    source_ip VARCHAR(45),
    details TEXT NOT NULL DEFAULT '{}'
);

CREATE INDEX idx_audit_events_occurred_at ON audit_events (occurred_at);
CREATE INDEX idx_audit_events_actor_identifier ON audit_events (actor_identifier);
CREATE INDEX idx_audit_events_event_type ON audit_events (event_type);
