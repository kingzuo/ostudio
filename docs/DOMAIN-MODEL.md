# UOM Domain Model

OStudio owns a Unified Ontology Model (UOM). Application services and API contracts use these engine-independent domain types; Apache Jena is an infrastructure adapter.

## Core semantic elements

- **OntologyDefinition**: ontology identity, display name, namespace and description.
- **OntologyClass**: a business Concept with a stable OStudio ID, absolute URI, label, comment, optional superclass and semantic metadata.
- **OntologyProperty**: an Attribute (`DATATYPE`) or Relationship (`OBJECT`) with domain, range, optional inverse, OWL characteristics and semantic metadata.
- **OntologyConstraint**: a first-class structural business constraint targeting a property on its declared domain Concept, with a typed operator, severity, parameters and violation message.
- **Semantic metadata**: `definition`, `synonyms`, `scope` and `examples` are available on Concepts and Properties.
- **OntologyModel**: immutable UOM content with URI uniqueness, cross-element ID uniqueness, hierarchy checks and reference validation across Concepts, Properties and Constraints.

UOM does not require DDD tactical types. Its job is to represent business meaning, not to prescribe an application-domain implementation pattern.

## RDF mapping

The Jena adapter maps definitions, synonyms, scope notes and examples to SKOS annotation properties. Labels and comments map to RDFS. OWL/RDFS continue to represent class and property structure. A dedicated Jena SHACL adapter projects UOM constraints into SHACL NodeShapes and PropertyShapes; UOM remains the authoritative constraint definition.

## Semantic Query Runtime

The Runtime reads immutable published UOM snapshots and provides lexical concept search, concept detail, property navigation, constraint lookup and bounded semantic-context assembly. Runtime API responses use UOM domain contracts and do not expose Jena implementation types. Each response is tied to a published version; mutable drafts are not silently exposed to Agents. See [SEMANTIC-QUERY-RUNTIME-V1.md](SEMANTIC-QUERY-RUNTIME-V1.md).

## API

- `GET /api/ontologies/{id}/model` retrieves the editable UOM draft.
- `PUT /api/ontologies/{id}/model` replaces the editable UOM draft.
- `GET /api/ontologies/{id}/export` serializes the current UOM as Turtle.
- `POST /api/ontologies/{id}/import` imports the currently supported RDF/OWL subset while retaining constraints whose targets remain compatible.
- `GET /api/ontologies/{id}/constraints/shapes` exports generated SHACL shapes.
- `POST /api/ontologies/{id}/validate-uom` validates a data graph against managed UOM constraints.
- `GET /api/ontologies/{id}/semantic/**` exposes version-pinned Agent-facing semantic query APIs.

Draft UOM is persisted in PostgreSQL. Published snapshots are immutable version records. TDB2 stores a derived RDF graph that can be rebuilt from PostgreSQL.

## Compatibility and current limits

Older UOM JSON without semantic metadata remains readable; absent metadata defaults to empty values. The current hierarchy supports one superclass per Concept. Multiple inheritance, cross-property/SPARQL constraints, business-rule DSL, vector search, source-data mappings and MCP transport remain future increments.

UOM types must not expose Jena `Model`, `Resource`, `OntClass` or other engine-specific types.
