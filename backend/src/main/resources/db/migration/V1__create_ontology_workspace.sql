CREATE TABLE ontology_workspace (
    id UUID PRIMARY KEY,
    name VARCHAR(240) NOT NULL,
    namespace TEXT NOT NULL,
    description TEXT,
    model_json TEXT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_ontology_workspace_updated_at ON ontology_workspace (updated_at DESC);
