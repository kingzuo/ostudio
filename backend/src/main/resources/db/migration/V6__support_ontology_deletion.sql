-- Keep audit history append-only while allowing its workspace reference to be detached.
ALTER TABLE ontology_audit_event
    DROP CONSTRAINT fk_audit_ontology;

ALTER TABLE ontology_audit_event
    ADD CONSTRAINT fk_audit_ontology
    FOREIGN KEY (ontology_id) REFERENCES ontology_workspace(id)
    ON DELETE SET NULL;

CREATE OR REPLACE FUNCTION prevent_audit_event_mutation() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND OLD.ontology_id IS NOT NULL
       AND NEW.ontology_id IS NULL
       AND OLD.id = NEW.id
       AND OLD.actor = NEW.actor
       AND OLD.event_type = NEW.event_type
       AND OLD.details = NEW.details
       AND OLD.correlation_id = NEW.correlation_id
       AND OLD.occurred_at = NEW.occurred_at THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'ontology audit events are append-only';
END;
$$ LANGUAGE plpgsql;

ALTER TABLE ontology_audit_event
    DROP CONSTRAINT ontology_audit_event_event_type_check;

ALTER TABLE ontology_audit_event
    ADD CONSTRAINT ontology_audit_event_event_type_check
    CHECK (event_type IN (
      'CREATE','UPDATE_DRAFT','IMPORT','SUBMIT_REVIEW','APPROVE','REJECT',
      'PUBLISH','RESTORE','ADD_DEPENDENCY','UPDATE_DEPENDENCY','REMOVE_DEPENDENCY','DELETE'
    ));

-- Published snapshots remain immutable and are retained as detached archives.
ALTER TABLE ontology_version
    ADD COLUMN deleted_ontology_id UUID;

ALTER TABLE ontology_version
    DROP CONSTRAINT ontology_version_ontology_id_fkey;

ALTER TABLE ontology_version
    ALTER COLUMN ontology_id DROP NOT NULL;

ALTER TABLE ontology_version
    ADD CONSTRAINT fk_version_ontology
    FOREIGN KEY (ontology_id) REFERENCES ontology_workspace(id)
    ON DELETE SET NULL;

CREATE OR REPLACE FUNCTION reject_ontology_version_mutation() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND OLD.ontology_id IS NOT NULL
       AND NEW.ontology_id IS NULL
       AND OLD.id = NEW.id
       AND OLD.version_number = NEW.version_number
       AND OLD.label = NEW.label
       AND OLD.snapshot_json = NEW.snapshot_json
       AND OLD.turtle = NEW.turtle
       AND OLD.dependency_manifest_json = NEW.dependency_manifest_json
       AND OLD.created_at = NEW.created_at THEN
        NEW.deleted_ontology_id := OLD.ontology_id;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Published ontology versions are immutable';
END;
$$ LANGUAGE plpgsql;
