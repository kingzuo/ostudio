# UOM Domain Model

OStudio owns a Unified Ontology Model (UOM). Application services and API contracts use these domain types; Apache Jena is an infrastructure adapter.

## Core concepts

- **OntologyDefinition**: identity, display name, namespace and description.
- **OntologyClass**: a business concept with a stable ID and absolute URI; this iteration supports one optional superclass.
- **OntologyProperty**: a semantic attribute or relationship with domain and range.
- **DATATYPE**: property range is an XSD datatype URI.
- **OBJECT**: property range must reference a class in the same model.
- **OntologyModel**: immutable aggregate content with duplicate-URI and reference validation.

## API

- `GET /api/ontologies/{id}/model` retrieves the UOM.
- `PUT /api/ontologies/{id}/model` replaces the UOM.
- `GET /api/ontologies/{id}/export` serializes the current UOM as Turtle.

Drafts are still held in process memory. Persistence, incremental editing commands, multiple inheritance, SHACL, import and immutable published snapshots are later milestones.

## Boundary

UOM types must not expose Jena `Model`, `Resource`, `OntClass` or other engine-specific types. The adapter translates the aggregate into RDF/OWL so the domain remains stable if the semantic engine changes.
