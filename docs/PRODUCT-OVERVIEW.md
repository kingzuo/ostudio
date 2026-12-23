# OStudio Product Overview

## 1. Product definition

OStudio is an Enterprise Ontology Engineering Platform. It provides a governed engineering lifecycle for defining enterprise business semantics and making those semantics consumable by software systems and AI agents.

The central problem is not merely converting database schemas into RDF. It is establishing a canonical semantic layer that captures what enterprise concepts mean, how they relate, what constraints apply, and which published version is authoritative.

## 2. Primary modeling direction: top-down

The primary workflow starts from business understanding: identify business domains and semantic boundaries; define concepts and precise meanings; define attributes and relationships; add semantic metadata and constraints; review and publish immutable versions; expose published semantics through stable runtime APIs.

Bottom-up schema discovery can help map existing databases and APIs to known concepts, reveal candidate concepts, or identify semantic gaps. It complements the top-down process; it does not replace business semantic design.

## 3. UOM is the canonical semantic model

Unified Ontology Model (UOM) is OStudio's canonical, engine-independent model. It captures concepts, properties, relationships, semantic annotations and structural constraints.

UOM is the source of truth. RDF/OWL and SHACL are interoperable representations and execution projections produced by adapters. Apache Jena is an implementation choice behind semantic ports, not the definition of UOM.

UOM is not a mandatory DDD tactical model. DDD may be used as an analysis aid, but Aggregate, Entity, Value Object and Domain Event are not mandatory first-class element types.

## 4. Product capabilities

### Ontology Studio

Business concept and property modeling; visual graph and hierarchy editing; semantic metadata and constraint management; import/export and validation; versioning, review, approval, publishing and audit; multi-ontology dependency management.

### Ontology Runtime

The current Semantic Query Runtime V1 supports lexical concept search, concept detail, property navigation, constraint lookup and bounded semantic-context assembly over immutable published UOM versions.

The runtime is intended to become the stable semantic access layer for applications and agents. Its current contract returns semantic definitions, not operational business records.

### Agent consumption

The intended interaction is: an Agent interprets a request and identifies relevant business concepts; queries OStudio for definitions, properties, relationships, constraints and dependencies; receives bounded context tied to a published version; then uses that context to reason, answer, or plan an operation against separately connected enterprise systems.

OStudio defines semantic meaning. Operational data remains in databases, APIs and enterprise platforms until source mappings and data-access capabilities are implemented.

## 5. Product boundaries

OStudio is not currently a general-purpose database or data warehouse, a live operational data query engine, a complete business-rule execution platform, a complete DDD modeling suite, an autonomous ontology authoring system, or an MCP server / agent orchestration platform. These are potential integrations or future capabilities, not current product claims.

## 6. Design principles

- Business semantics are explicit, governed and versioned.
- UOM contracts are independent of RDF engine implementation details.
- Published semantic context is immutable and reproducible.
- Structural constraints are distinct from executable business rules.
- AI-generated changes are proposals; validation and human approval remain necessary.
- Prefer a modular monolith until operational boundaries justify service extraction.
