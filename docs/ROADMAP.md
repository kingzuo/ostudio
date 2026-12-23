# OStudio Roadmap

This roadmap describes intended product direction, not a promise that every item is scheduled or already implemented. Completed capabilities are listed in [FEATURES.md](FEATURES.md).

## Guiding direction

Build a governed semantic foundation before adding agent execution. The sequence is: model business meaning → validate and govern it → publish immutable versions → expose semantic context → connect semantic meaning to enterprise data → enable agents to use it safely.

## Phase 1 — Ontology Studio foundation

**Status: Core MVP implemented; iterative UX and modeling improvements continue.**

- Top-down UOM modeling for concepts, attributes and relationships.
- Semantic metadata and first-class structural constraints.
- Visual canvas, hierarchy and RDF/OWL interoperability.
- Draft persistence, review, approval, publication and version history.
- Multi-ontology dependency governance.
- Authentication, RBAC and audit.

Further work: improve modeling ergonomics, validation feedback, large-ontology usability, import conflict resolution and governance visibility.

## Phase 2 — Semantic Query Runtime

**Status: V1 implemented.**

- Lexical concept search.
- Concept detail and hierarchy navigation.
- Property/relationship navigation.
- Constraint lookup.
- Bounded semantic context over immutable published versions.

Further work: improve query relevance, add richer traversal controls, expose dependency-aware context more flexibly, and define stable runtime compatibility/versioning guarantees.

## Phase 3 — Business rules

**Status: Planned.**

- Define a first-class business Rule Model distinct from OWL and SHACL.
- Design a portable rule DSL and validation model.
- Bind rules to UOM concepts, properties and business operations.
- Add deterministic rule evaluation and explainable results.
- Govern rule changes with the same draft/review/publish lifecycle.

## Phase 4 — Enterprise data integration

**Status: Planned.**

- Define mappings from UOM concepts/properties to database schemas, tables, columns and API fields.
- Support assisted schema discovery as a bottom-up input.
- Preserve the distinction between discovered physical structures and approved business semantics.
- Add mapping validation, lineage and versioning.
- Introduce controlled query planning and access to live instance data.

## Phase 5 — Agent and MCP integration

**Status: Planned.**

- Expose semantic search, detail, context and validation as stable Agent-facing tools.
- Add MCP transport after runtime contracts and authorization boundaries are stable.
- Return provenance, published version identifiers and constraint context with tool results.
- Support read-only semantic discovery first; gate write operations behind explicit authorization and governance.
- Keep agent orchestration outside the core ontology model.

## Phase 6 — AI-assisted ontology engineering

**Status: Planned.**

- Convert natural-language business requirements into UOM draft proposals.
- Use existing schemas and documents as evidence for candidate concepts and mappings.
- Show provenance and uncertainty for generated suggestions.
- Validate proposals against UOM rules and existing ontology content.
- Require human review and approval before publication.

## Non-goals

- Replacing enterprise databases or data warehouses.
- Making RDF/OWL the only user-facing business model.
- Forcing all organizations into DDD tactical patterns.
- Allowing AI to publish ontology changes without governance.
- Splitting the modular monolith into microservices before there is a concrete operational need.

## Delivery discipline

Every feature should have a product-level semantic requirement, a UOM/API contract where applicable, a migration and backward-compatibility plan, automated tests and CI evidence, and updated feature status and documentation.
