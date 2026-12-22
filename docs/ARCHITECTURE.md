# OStudio Architecture

OStudio is an enterprise ontology engineering platform. It provides a top-down environment for defining business semantics and a runtime foundation for applications and AI agents to consume those semantics.

## Modules

- **Ontology Studio**: business-semantic modeling, visualization, versioning, review and governance.
- **UOM domain**: canonical, engine-independent concepts, attributes, relationships, semantic metadata and first-class structural constraints.
- **Ontology application**: use cases, validation orchestration, persistence coordination and export/import.
- **Semantic Query Runtime**: concept discovery, concept detail, property navigation, constraint lookup and bounded semantic-context assembly over immutable published UOM versions.
- **Ontology engine port**: semantic operations required by the application.
- **Jena adapter**: RDF/OWL serialization, parsing and reasoning; a dedicated SHACL adapter projects UOM constraints into executable validation shapes.
- **PostgreSQL persistence**: source of truth for workspace metadata, editable UOM drafts and immutable version snapshots.
- **TDB2 adapter**: rebuildable RDF/OWL named-graph projection.
- **Data integration (planned)**: mappings from semantic concepts and properties to databases, APIs and enterprise data platforms.

## Architectural decisions

1. UOM is the canonical business-semantic model. UI and application services must not expose Jena classes.
2. UOM is not a DDD tactical-model generator. DDD concepts may inform analysis but are not mandatory UOM element types.
3. Jena is an adapter behind semantic ports; it must not define the business meaning or full capability boundary of UOM.
4. OWL/RDFS describe concepts, classification and semantic relationships. SHACL validates graph/data shapes. Business rules are modeled separately.
5. PostgreSQL is the source of truth for editable workspaces and UOM JSON snapshots.
6. TDB2 stores a derived named graph per ontology. Graph URIs use `urn:ostudio:ontology:{ontologyId}`.
7. Publishing freezes the current UOM JSON and Turtle serialization in an append-only PostgreSQL version record.
8. PostgreSQL and TDB2 do not share a distributed transaction. TDB2 is a rebuildable projection synchronized after writes and reconciled at application startup. A transactional outbox is a future reliability improvement.
9. Draft state is mutable. Published snapshots are immutable version records; review, approval, authentication, RBAC and audit capabilities are implemented in the current MVP and continue to evolve.
10. Database schema relationships and ontology relationships are distinct; a foreign key is not automatically a business meaning.
11. AI-generated ontology changes are proposals and require validation and human approval.
12. Start as a modular monolith. Extract services only when justified.
13. Semantic query contracts read immutable published UOM snapshots and remain independent of RDF/Jena implementation details. Agent context is bounded and version-addressable.

## Delivery direction

1. Top-down UOM semantic modeling and governance.
2. Managed UOM constraints and SHACL-backed validation.
3. Semantic Query Runtime: concept search, detail, relationship navigation, constraint retrieval and context assembly.
4. Business-rule model/DSL.
5. Semantic mappings to database/API sources.
6. Agent integration, including MCP tools.
7. Optional AI-assisted draft generation and bottom-up schema discovery.

## Multi-ontology dependencies

Dependencies are platform governance metadata, separate from UOM. Edges point from the dependent source ontology to its upstream target. The initial relationship types are IMPORT and EXTEND. Publishing resolves dependencies to immutable target versions and stores a dependency lock manifest plus Turtle checksum in the source version snapshot. See [DEPENDENCY-MODEL.md](DEPENDENCY-MODEL.md).
