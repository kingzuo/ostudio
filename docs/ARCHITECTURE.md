# OStudio Architecture

OStudio is an enterprise ontology authoring and governance workbench, not a thin UI wrapper around Apache Jena.

## Modules
- Workbench UI: bilingual canvas, inspector and project navigation.
- Ontology application: use cases, validation orchestration, persistence coordination and export.
- UOM domain: engine-independent classes, properties, relationships and identifiers.
- Ontology engine port: semantic operations required by the application.
- Jena adapter: RDF/OWL serialization and parsing.
- Graph store port: persistent named-graph operations independent of the TDB2 implementation.
- PostgreSQL persistence: workspace metadata and editable UOM drafts.
- TDB2 adapter: generated RDF/OWL named graphs.
- Governance: immutable version snapshots and publication; review, approval and permissions remain future increments.

## Decisions
1. UOM is the canonical editing model. UI and application services must not expose Jena classes.
2. Jena is an adapter behind OntologyEnginePort; graph persistence is behind OntologyGraphStorePort.
3. OWL/RDFS describe semantic meaning. SHACL validates data shapes. Do not conflate them.
4. PostgreSQL is the source of truth for editable workspaces and UOM JSON snapshots.
5. TDB2 stores a derived named graph per ontology. Graph URIs use `urn:ostudio:ontology:{ontologyId}`.
6. Publishing freezes the current UOM JSON and Turtle serialization in an append-only PostgreSQL version record. Per-ontology numbering is serialized with a row lock; a database trigger rejects update/delete of published snapshots.
7. PostgreSQL and TDB2 do not share a distributed transaction. PostgreSQL commits first; TDB2 is a rebuildable projection synchronized after writes and reconciled at application startup.
8. Draft state is mutable. Published versions are immutable snapshots; approval workflow and actor provenance are future increments.
9. Database schema relationships and ontology relationships are distinct; a foreign key is not automatically a business meaning.
10. AI-generated ontology changes are proposals and require validation and human approval.
11. Start as a modular monolith. Extract services only when justified.

## Delivery sequence
1. Executable skeleton.
2. UOM CRUD and Jena Turtle export/import.
3. Vue Flow editor and model inspector.
4. SHACL validation.
5. PostgreSQL metadata/draft persistence and TDB2 RDF graph persistence.
6. Immutable version snapshots and publication API.
7. Review, approval and actor provenance.
8. Schema import, mappings, governance and AI-assisted proposals.


## Multi-ontology dependencies

Dependencies are platform governance metadata, separate from UOM. Edges point from the dependent source ontology to its upstream target. The initial relationship types are IMPORT and EXTEND; ambiguous INCLUDE semantics are deferred. PostgreSQL stores dependency edges, prevents self/duplicate edges, and serializes graph mutations while cycle detection runs. Publishing resolves each direct edge to an immutable target version and stores a dependency lock manifest plus Turtle checksum in the source version snapshot. RDF graph composition and recursive dependency closure are later increments. See [DEPENDENCY-MODEL.md](DEPENDENCY-MODEL.md).
