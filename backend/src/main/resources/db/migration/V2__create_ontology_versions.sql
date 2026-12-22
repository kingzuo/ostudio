CREATE TABLE ontology_version (
    id UUID PRIMARY KEY,
    ontology_id UUID NOT NULL REFERENCES ontology_workspace(id) ON DELETE RESTRICT,
    version_number INTEGER NOT NULL CHECK (version_number > 0),
    label VARCHAR(240) NOT NULL,
    snapshot_json TEXT NOT NULL,
    turtle TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_ontology_version_number UNIQUE (ontology_id, version_number)
);
CREATE INDEX idx_ontology_version_created_at ON ontology_version (ontology_id, created_at DESC);

-- Published versions are immutable. Corrections must be published as a new version.
CREATE FUNCTION reject_ontology_version_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Published ontology versions are immutable';
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER trg_ontology_version_immutable
BEFORE UPDATE OR DELETE ON ontology_version
FOR EACH ROW EXECUTE FUNCTION reject_ontology_version_mutation();
