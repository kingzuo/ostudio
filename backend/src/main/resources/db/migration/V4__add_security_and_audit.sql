CREATE TABLE ostudio_user (
    id UUID PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','MODELER','REVIEWER','VIEWER')),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL
);

ALTER TABLE ontology_workspace
    ADD COLUMN submitted_by VARCHAR(80),
    ADD COLUMN reviewed_by VARCHAR(80);

CREATE TABLE ontology_audit_event (
    id UUID PRIMARY KEY,
    ontology_id UUID,
    actor VARCHAR(80) NOT NULL,
    event_type VARCHAR(32) NOT NULL CHECK (event_type IN
      ('CREATE','UPDATE_DRAFT','IMPORT','SUBMIT_REVIEW','APPROVE','REJECT','PUBLISH','RESTORE')),
    details TEXT NOT NULL DEFAULT '{}',
    correlation_id UUID NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_audit_ontology FOREIGN KEY (ontology_id) REFERENCES ontology_workspace(id)
);

CREATE INDEX ix_audit_ontology_time ON ontology_audit_event(ontology_id, occurred_at DESC);
CREATE INDEX ix_audit_actor_time ON ontology_audit_event(actor, occurred_at DESC);

CREATE OR REPLACE FUNCTION prevent_audit_event_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'ontology audit events are append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_event_no_update
BEFORE UPDATE OR DELETE ON ontology_audit_event
FOR EACH ROW EXECUTE FUNCTION prevent_audit_event_mutation();
