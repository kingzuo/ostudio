# Ontology Dependency Model

## Scope

A dependency is platform metadata connecting two independently managed ontology workspaces. It is not copied into the source UOM and does not imply that the source owns or may edit the target.

The edge direction is explicit: **source ontology depends on target ontology**.

## Relationship types

- `IMPORT`: the source references concepts defined by the target. It is a semantic reference, not a content copy.
- `EXTEND`: the source intentionally specializes or extends the target's semantic vocabulary while preserving upstream provenance.

`INCLUDE` is intentionally deferred. Its meaning could imply graph union, namespace inclusion, or content aggregation; those are materially different operations and should not be hidden behind one relationship label.

## Version policy

- A non-null `locked_version_id` pins the dependency to an immutable published version.
- A null `locked_version_id` means follow the latest published version at the time the source ontology is published.
- Publishing resolves every direct dependency to a published version and stores an immutable manifest in `ontology_version.dependency_manifest_json`.
- The manifest records target ontology identity/name, version identity/number, relationship type, and SHA-256 of the exact stored Turtle serialization.
- A missing published version blocks publication. A locked version must belong to the selected target ontology.
- Historical source versions retain their manifest even if the target later publishes a new version.

The lock manifest is resolved recursively. Each target version contributes its own frozen dependency manifest, so downstream versions retain the exact transitive version closure selected when their upstream versions were published. The manifest is emitted in dependency-first order and each entry carries a depth and Turtle checksum. Legacy versions with an empty manifest remain valid.\n\nThe read-only `GET /api/ontologies/{id}/semantic-view` endpoint composes the latest published root Turtle with the exact upstream Turtle snapshots listed in its lock manifest. Composition happens in the Jena adapter and does not mutate source snapshots, drafts, or TDB2 named graphs. This is a semantic union view, not a source-copy operation. Namespace-prefix collisions are handled conservatively; RDF namespace URIs and triples remain authoritative.

## Graph integrity

- Self-dependencies are rejected by both service validation and a database check constraint.
- Duplicate source/target edges are rejected by a unique constraint.
- A proposed edge is rejected if the target can already reach the source.
- Dependency mutations take a PostgreSQL table lock inside the transaction before checking the graph. This serializes concurrent edge mutations and prevents two concurrent requests from creating a cycle through a write skew.
- The graph API returns the reachable dependency closure with source-to-target edges.

## API

- `GET /api/ontologies/{id}/dependencies`
- `GET /api/ontologies/{id}/dependency-graph`
- `POST /api/ontologies/{id}/dependencies`
- `PUT /api/ontologies/{id}/dependencies/{dependencyId}`
- `DELETE /api/ontologies/{id}/dependencies/{dependencyId}`

Create/update body:

```json
{
  "targetOntologyId": "UUID",
  "dependencyType": "IMPORT",
  "lockedVersionId": null,
  "namespacePrefix": "core"
}
```

A null version ID follows latest; a supplied version ID locks the dependency.

## Security and audit

Only ADMIN and MODELER can mutate dependencies. Reads follow ontology read permissions. Every mutation creates an append-only audit event. Dependency data is stored separately from UOM so that engine adapters remain independent of governance metadata.
