# OStudio Architecture

OStudio is an enterprise ontology authoring and governance workbench, not a thin UI wrapper around Apache Jena.

## Modules
- Workbench UI: canvas, inspector and project navigation.
- Ontology application: use cases, validation orchestration and export.
- UOM domain: engine-independent classes, properties, relationships and identifiers.
- Ontology engine port: semantic operations required by the application.
- Jena adapter: RDF/OWL serialization, parsing, query and future reasoning.
- Governance (planned): immutable versions, review, publication and permissions.
- Persistence (planned): PostgreSQL for platform metadata; TDB2 for RDF datasets.

## Decisions
1. UOM is the canonical editing model. UI and application services must not expose Jena classes.
2. Jena is an adapter behind OntologyEnginePort.
3. OWL/RDFS describe semantic meaning. SHACL validates data shapes. Do not conflate them.
4. Draft state is mutable. A published version is an immutable snapshot with provenance.
5. Database schema relationships and ontology relationships are distinct; a foreign key is not automatically a business meaning.
6. AI-generated ontology changes are proposals and require validation and human approval.
7. Start as a modular monolith. Extract services only when justified.

## Delivery sequence
1. Executable skeleton.
2. UOM CRUD and Jena Turtle export/import.
3. Vue Flow editor and model inspector.
4. SHACL validation.
5. PostgreSQL/TDB2 persistence and immutable versions.
6. Schema import, mappings, governance and AI-assisted proposals.
