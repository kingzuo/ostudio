CREATE TABLE ontology_dependency (
    id UUID PRIMARY KEY,
    source_ontology_id UUID NOT NULL REFERENCES ontology_workspace(id),
    target_ontology_id UUID NOT NULL REFERENCES ontology_workspace(id),
    dependency_type VARCHAR(16) NOT NULL CHECK (dependency_type IN ('IMPORT', 'EXTEND')),
    locked_version_id UUID REFERENCES ontology_version(id),
    namespace_prefix VARCHAR(80),
    created_by VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_ontology_dependency_not_self CHECK (source_ontology_id <> target_ontology_id),
    CONSTRAINT uk_ontology_dependency_pair UNIQUE (source_ontology_id, target_ontology_id)
);

CREATE INDEX ix_ontology_dependency_target ON ontology_dependency(target_ontology_id);
ALTER TABLE ontology_version
    ADD COLUMN dependency_manifest_json TEXT NOT NULL DEFAULT '[]';

ALTER TABLE ontology_audit_event DROP CONSTRAINT ontology_audit_event_event_type_check;
ALTER TABLE ontology_audit_event ADD CONSTRAINT ontology_audit_event_event_type_check
    CHECK (event_type IN ('CREATE','UPDATE_DRAFT','IMPORT','SUBMIT_REVIEW','APPROVE','REJECT',
      'PUBLISH','RESTORE','ADD_DEPENDENCY','UPDATE_DEPENDENCY','REMOVE_DEPENDENCY'));
