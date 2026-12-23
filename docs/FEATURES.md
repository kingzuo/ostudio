# OStudio Feature Matrix

This document distinguishes capabilities present in the repository from planned work. “Implemented” means the codebase contains the capability; it does not imply a successful deployment to every environment.

## Implemented

| Area | Capability | Notes |
|---|---|---|
| Workspace | Ontology lifecycle | Create/list/manage; administrator deletion protects dependent resources |
| Modeling | Concepts/classes | UOM class representation, labels, comments and semantic identifiers |
| Modeling | Attributes and relationships | Datatype and object properties with domain/range semantics |
| Modeling | Class hierarchy | Current model supports one superclass per concept |
| Canvas | Visual graph editing | Directed relationship arrows, grid and view adjustment |
| Semantic metadata | Definition, synonyms, scope, examples | Available on concepts and properties |
| Identity | URI and element identity validation | Supports distinct Chinese-language concept names |
| Constraints | First-class UOM constraints | REQUIRED, MIN_COUNT, MAX_COUNT, DATATYPE, CLASS, PATTERN, MIN_LENGTH, MAX_LENGTH, MIN_INCLUSIVE, MAX_INCLUSIVE |
| Constraints | Severity and messages | INFO, WARNING, VIOLATION |
| RDF | Turtle import/export | Implemented through Apache Jena adapter |
| RDF | SKOS annotation projection | Maps definition, synonyms, scope and examples |
| Validation | SHACL projection | UOM constraints projected to SHACL shapes |
| Validation | Managed validation API | Validates supplied data Turtle against managed constraints |
| Persistence | PostgreSQL workspace and drafts | PostgreSQL is the source of truth |
| Persistence | TDB2 graph projection | Named graphs are derived and reconciled from PostgreSQL |
| Versioning | Immutable published snapshots | UOM and Turtle snapshots with version history |
| Governance | Review and publish workflow | Submit, review, approve/reject, publish and restore |
| Governance | Version comparison | Compare version snapshots |
| Dependencies | Multi-ontology dependencies | IMPORT / EXTEND, version locking and cycle protection |
| Dependencies | Dependency manifests and semantic view | Published dependency resolution and read-only composed view |
| Security | Authentication and RBAC | ADMIN, MODELER, REVIEWER, VIEWER |
| Security | Reviewer separation | Submitter cannot review their own submission |
| Security | User administration and audit | Account lifecycle and append-only audit events |
| Runtime | Concept search and detail | Deterministic lexical search over published UOM |
| Runtime | Property and constraint navigation | Published-version semantic lookup |
| Runtime | Bounded semantic context | Version-addressable and bounded context response |
| Delivery | Docker Compose | PostgreSQL, backend, frontend and persistent volumes |
| Delivery | GitHub Actions | CI and optional/manual production deployment workflow |

## Current limitations

The following should not be represented as implemented:

- Vector/embedding semantic search.
- Live database/API schema introspection and semantic mapping workflows.
- Mapping UOM concepts/properties to operational database tables, columns, API fields or data products.
- Querying live business instance records through semantic concepts.
- Business-rule DSL, rule lifecycle and rule execution engine.
- MCP server/tools for external Agents.
- Agent orchestration or autonomous execution.
- AI-assisted ontology draft generation with human approval workflow.
- Multiple inheritance in the current UOM hierarchy.
- Advanced cross-property, SPARQL or class-level logical constraints beyond the current property-targeted constraint model.
- Production deployment status for any specific server unless independently verified.

## Verification notes

- Backend unit and PostgreSQL/Testcontainers integration tests are part of CI.
- Frontend production build/type checking is part of CI.
- Docker image build checks are part of CI.
- Passing CI verifies the tested commit and workflow; it does not prove production deployment or runtime behavior on a particular server.
