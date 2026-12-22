ALTER TABLE ontology_workspace
    ADD COLUMN workflow_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN review_comment TEXT,
    ADD COLUMN submitted_at TIMESTAMPTZ,
    ADD COLUMN reviewed_at TIMESTAMPTZ;

ALTER TABLE ontology_workspace
    ADD CONSTRAINT ck_ontology_workspace_workflow_status
    CHECK (workflow_status IN ('DRAFT', 'IN_REVIEW', 'APPROVED', 'REJECTED'));
