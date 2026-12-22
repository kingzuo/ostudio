# OStudio

**Enterprise Ontology Studio** — an enterprise-oriented ontology modeling and governance workbench.

OStudio provides a bilingual visual workspace for defining business concepts, properties and semantic relationships, with RDF/OWL serialization powered by Apache Jena.

## Current capabilities

- Chinese / English workbench with persistent language preference.
- UOM-based ontology class and property editing.
- Turtle import and export through the Jena adapter.
- SHACL validation kept separate from OWL semantic modeling.
- PostgreSQL persistence for ontology metadata and editable UOM drafts.
- Apache Jena TDB2 named graphs for persisted RDF/OWL projections.
- Startup reconciliation that rebuilds TDB2 graphs from PostgreSQL drafts.
- Immutable published versions with versioned UOM and Turtle snapshots.
- Spring Security authentication, four RBAC roles, reviewer separation, and append-only audit history.
- Bilingual administrator console for account creation, role changes, account activation/deactivation, and password resets.

## Technology baseline

- Backend: Java 21, Spring Boot 3.4.x, Spring Data JPA, Flyway, Apache Jena 5.4.x.
- Frontend: Vue 3, TypeScript, Vite, Element Plus, Vue Flow.
- Metadata and draft store: PostgreSQL 16.
- Semantic graph store: Apache Jena TDB2.

## Quick start

### Prerequisites

- JDK 21+
- Maven 3.9+
- Node.js 20+
- Docker Compose

### Start PostgreSQL

From the repository root:

```bash
docker compose up -d postgres
```

The development defaults are database `ostudio`, user `ostudio`, password `ostudio_dev`. Override `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` for other environments.

### Start backend

```bash
cd backend
OSTUDIO_BOOTSTRAP_ADMIN_USERNAME=admin OSTUDIO_BOOTSTRAP_ADMIN_PASSWORD='use-a-unique-password-of-12-characters-or-more' mvn spring-boot:run
```

Flyway applies database migrations on startup (V1 workspace persistence, V2 immutable ontology versions, V3 review workflow, V4 authentication and audit). The backend uses `./data/tdb2` for its local TDB2 store by default; override with `TDB2_LOCATION`. Local data is ignored by Git.

The bootstrap administrator is created only when the configured username does not exist. No default credentials are committed. The API uses HTTP Basic; use HTTPS outside local development. Administrators can manage accounts in the UI or through `POST /api/admin/users`, `PUT /api/admin/users/{username}`, and `POST /api/admin/users/{username}/password`. Roles are `ADMIN`, `MODELER`, `REVIEWER`, and `VIEWER`. See [Security and Audit](docs/SECURITY-AND-AUDIT.md).

Backend health endpoint: http://localhost:8080/api/health

### Start frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend: http://localhost:5173

## Persistence model

PostgreSQL is the source of truth for ontology workspace metadata and editable UOM drafts. TDB2 stores the named RDF graph generated from each draft. The two stores do not participate in a distributed transaction: PostgreSQL commits first, TDB2 is synchronized as a projection, and startup reconciliation retries projection generation from PostgreSQL. Published versions are stored as immutable UOM/Turtle snapshots in PostgreSQL with monotonically increasing per-ontology version numbers. See [Persistence Design](docs/PERSISTENCE.md).

## Architecture principles

1. Keep the Unified Ontology Model (UOM) independent from Apache Jena APIs.
2. Access semantic capabilities through engine and graph-store ports.
3. Separate OWL semantic definitions from SHACL data constraints.
4. Treat drafts as editable state and published versions as immutable snapshots.
5. Database schema relationships and ontology relationships are distinct; a foreign key is not automatically a business meaning.
6. AI-generated ontology changes are proposals and require validation and human approval.
7. Keep a modular monolith until real operational boundaries justify services.

See [Architecture](docs/ARCHITECTURE.md) for details.

## Tests

Run backend unit and integration tests with `mvn -B -f backend/pom.xml test`. The PostgreSQL integration test uses Testcontainers and requires Docker; it starts PostgreSQL 16 and applies the full Flyway migration chain. The test is not skipped when Docker is unavailable, so the GitHub Actions backend job fails fast if the integration environment is broken. Frontend type checking and production build run with `cd frontend && npm install && npm run build`.

## License

TBD.
