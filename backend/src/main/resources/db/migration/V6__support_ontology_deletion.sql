ALTER TABLE ontology_audit_event
    DROP CONSTRAINT fk_audit_ontology;

ALTER TABLE ontology_audit_event
    ADD CONSTRAINT fk_audit_ontology
    FOREIGN KEY (ontology_id) REFERENCES ontology_workspace(id)
    ON DELETE SET NULL;

ALTER TABLE ontology_audit_event
    DROP CONSTRAINT ontology_audit_event_event_type_check;

ALTER TABLE ontology_audit_event
    ADD CONSTRAINT ontology_audit_event_event_type_check
    CHECK (event_type IN (
      'CREATE','UPDATE_DRAFT','IMPORT','SUBMIT_REVIEW','APPROVE','REJECT',
      'PUBLISH','RESTORE','ADD_DEPENDENCY','UPDATE_DEPENDENCY','REMOVE_DEPENDENCY','DELETE'
    ));
