# OStudio

**Enterprise Ontology Studio** — an enterprise ontology engineering workbench for defining, governing and serving business semantics.

OStudio follows a **top-down ontology modeling** approach. Teams define business concepts, attributes, relationships and constraints in a canonical model, govern changes through review and immutable publication, and expose published semantics to applications and AI agents through a versioned query runtime.

- 中文文档: [README.zh-CN.md](README.zh-CN.md)
- Product vision: [docs/PRODUCT-OVERVIEW.md](docs/PRODUCT-OVERVIEW.md)
- Implemented feature matrix: [docs/FEATURES.md](docs/FEATURES.md)
- Roadmap: [docs/ROADMAP.md](docs/ROADMAP.md)
- Architecture: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## Product principles

- **UOM is the source of semantic truth.** The Unified Ontology Model is OStudio's canonical, engine-independent representation of enterprise business meaning.
- **Top-down first.** Business semantics are modeled intentionally; database-schema discovery is a complementary path, not the primary workflow.
- **Jena is an adapter, not the domain model.** Apache Jena handles RDF/OWL serialization, parsing, graph storage and reasoning behind engine ports.
- **Governance matters.** Drafts, review, approval, immutable published versions, dependency locks, RBAC and audit are part of the engineering lifecycle.
- **Agent context is explicit and bounded.** Runtime APIs return structured semantic context tied to a published version.
- **Not a DDD tactical-model generator.** DDD can inform analysis, but Aggregate, Entity, Value Object and Domain Event are not mandatory UOM element types.

## Current capabilities

- Bilingual (Chinese / English) ontology workspace.
- Ontology lifecycle management, including administrator-authorized deletion with dependency protection.
- Visual modeling of concepts/classes, datatype attributes and object relationships.
- Class hierarchy with superclass selection; directed relationship edges and a grid-based modeling canvas.
- UOM semantic metadata on concepts and properties: definition, synonyms, scope and examples.
- First-class UOM constraints with 10 supported constraint kinds and severity levels.
- RDF/OWL Turtle import and export through the Apache Jena adapter; SKOS annotation mapping.
- SHACL projection of managed UOM constraints and validation APIs.
- PostgreSQL-backed workspace metadata, editable UOM drafts and immutable version snapshots.
- Jena TDB2 named-graph projection with startup reconciliation from PostgreSQL.
- Review workflow, publishing, version comparison and restore.
- Multi-ontology dependencies (IMPORT / EXTEND) with version locking, dependency manifests and composed semantic views.
- Authentication, four RBAC roles (ADMIN, MODELER, REVIEWER, VIEWER), reviewer separation, user administration and append-only audit.
- Semantic Query Runtime V1: lexical concept search, concept detail, property navigation, constraint lookup and bounded semantic-context assembly over published versions.
- Docker Compose deployment and GitHub Actions CI/CD workflows.

See [FEATURES.md](docs/FEATURES.md) for scope and limitations. “Implemented” means present in the repository; it does not by itself assert that the latest production deployment has succeeded.

## Architecture at a glance

| Layer | Responsibility |
|---|---|
| Ontology Studio | Modeling UI, visualization, versioning, review and governance |
| UOM | Canonical business concepts, properties, relationships, semantic metadata and constraints |
| Application services | Validation, lifecycle, persistence coordination, import/export and runtime orchestration |
| Semantic ports | Engine-independent contracts for semantic operations |
| Apache Jena adapters | RDF/OWL serialization, parsing, TDB2 and SHACL projection |
| PostgreSQL | Workspace metadata, editable drafts, governance data and immutable version snapshots |
| Semantic Query Runtime | Version-addressable semantic discovery and bounded Agent context |

Future capabilities such as business-rule DSL, mappings to operational databases/APIs, instance-data retrieval, MCP transport and AI-assisted ontology drafting are tracked separately in the [roadmap](docs/ROADMAP.md); they are not claimed as complete.

## Technology baseline

- Backend: Java 21, Spring Boot 3.4.x, Spring Data JPA, Flyway, Apache Jena 5.4.x.
- Frontend: Vue 3, TypeScript, Vite, Element Plus, Vue Flow.
- Metadata and draft store: PostgreSQL 16.
- Semantic graph store: Apache Jena TDB2.
- Deployment: Docker Compose; GitHub Actions for CI and optional production deployment.

## Quick start

### Prerequisites

- JDK 21+
- Maven 3.9+
- Node.js 20+
- Docker Compose

### Start PostgreSQL

From the repository root, run: docker compose up -d postgres

Development defaults are database ostudio, user ostudio, password ostudio_dev. Override DB_URL, DB_USERNAME and DB_PASSWORD for other environments.

### Start backend

From backend, set OSTUDIO_BOOTSTRAP_ADMIN_USERNAME and OSTUDIO_BOOTSTRAP_ADMIN_PASSWORD (at least 12 characters), then run: mvn spring-boot:run

Flyway applies migrations on startup. The backend uses ./data/tdb2 locally by default; override with TDB2_LOCATION. The bootstrap administrator is created only when the configured username does not exist. No default credentials are committed. Use HTTPS outside local development. See [Security and Audit](docs/SECURITY-AND-AUDIT.md).

Backend health endpoint: http://localhost:8080/api/health

### Start frontend

From frontend, run npm install and npm run dev.

Frontend: http://localhost:5173

## Persistence model

PostgreSQL is the source of truth for ontology workspace metadata, editable UOM drafts and immutable published snapshots. TDB2 stores derived RDF named-graph projections. The stores do not participate in a distributed transaction: PostgreSQL commits first, TDB2 is synchronized as a projection, and startup reconciliation retries projection generation from PostgreSQL. See [Persistence Design](docs/PERSISTENCE.md).

## Tests

Run backend tests with: mvn -B -f backend/pom.xml test

The PostgreSQL integration test uses Testcontainers and requires Docker. Frontend type checking and production build run with: cd frontend && npm install && npm run build

## Production deployment

See [Docker Compose Deployment](docs/DEPLOYMENT-DOCKER.md). The production frontend host port is configurable with OSTUDIO_HTTP_PORT (default 80); the deployment health check must target the same host port. Do not expose PostgreSQL or backend ports publicly. Put production traffic behind HTTPS.

## Documentation

- [Product overview](docs/PRODUCT-OVERVIEW.md)
- [Features and implementation status](docs/FEATURES.md)
- [Roadmap](docs/ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [UOM specification](docs/UOM-SPECIFICATION.md)
- [Domain model](docs/DOMAIN-MODEL.md)
- [Semantic Query Runtime V1](docs/SEMANTIC-QUERY-RUNTIME-V1.md)
- [Ontology dependency model](docs/DEPENDENCY-MODEL.md)
- [Review workflow](docs/WORKFLOW.md)
- [Persistence](docs/PERSISTENCE.md)
- [Security and audit](docs/SECURITY-AND-AUDIT.md)
- [Docker deployment](docs/DEPLOYMENT-DOCKER.md)

## License

TBD.
