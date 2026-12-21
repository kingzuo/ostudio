# OStudio

**Enterprise Ontology Studio** — an enterprise-oriented ontology modeling workbench.

OStudio provides a visual workspace for defining business concepts, properties and semantic relationships, with RDF/OWL serialization powered by Apache Jena.

## Current status

This repository is at the project bootstrap stage. The first milestone establishes the modular-monolith structure and a minimal runnable backend/frontend foundation. Persistence, SHACL validation, versioning and full visual editing are planned follow-up increments.

## Technology baseline

- Backend: Java 21, Spring Boot 3.4.x, Apache Jena 5.4.x
- Frontend: Vue 3, TypeScript, Vite, Element Plus, Vue Flow
- Infrastructure: PostgreSQL 16 (platform metadata), Apache Jena TDB2 (RDF persistence; integration pending)

## Quick start

### Prerequisites

- JDK 21+
- Maven 3.9+
- Node.js 20+
- Docker Compose (optional; for PostgreSQL)

### Backend

```bash
cd backend
mvn spring-boot:run
```

Backend health endpoint: http://localhost:8080/api/health

### Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend: http://localhost:5173

## Repository layout

```text
backend/    Spring Boot API and ontology domain
frontend/   Vue 3 modeling workspace
docs/       Architecture and development notes
```

## Architecture principles

1. Keep the Unified Ontology Model (UOM) independent from Apache Jena APIs.
2. Access semantic capabilities through an engine port and adapter.
3. Separate OWL semantic definitions from SHACL data validation.
4. Treat drafts as editable state and published versions as immutable snapshots.
5. Keep this as a modular monolith until real operational boundaries justify services.

See [Architecture](docs/ARCHITECTURE.md) for details.

## License

TBD.
