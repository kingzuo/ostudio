# Persistence Design

## Ownership

| Store | Owns | Does not own |
|---|---|---|
| PostgreSQL | Workspace identity, name, namespace, description, optimistic-lock version, editable UOM JSON | Jena runtime objects or query cache |
| TDB2 | RDF/OWL named graph generated from a workspace UOM | Workspace lifecycle or canonical editable state |

The `ontology_workspace` row is the source of truth. The `model_json` column stores the serialized UOM so the domain model remains independent of JPA and Jena. Flyway owns schema evolution; Hibernate runs with `ddl-auto=validate`.

## Graph projection

Each workspace maps to one TDB2 named graph:

```text
urn:ostudio:ontology:{workspace UUID}
```

A write first validates and stores the UOM in PostgreSQL. The application then compiles the UOM to Turtle through `OntologyEnginePort` and replaces the matching TDB2 named graph in a TDB2 write transaction. Reads and edits continue to use UOM; RDF export is served from the synchronized named graph when available.

## Failure and recovery

PostgreSQL and TDB2 do not share an XA/distributed transaction. If a graph projection update fails after the PostgreSQL commit, the UOM draft remains durable and authoritative. The service logs the projection failure and retries graph generation during application startup or the next export. This avoids treating a stale RDF graph as the canonical draft.

For production deployments, monitor projection-sync errors and move reconciliation to a durable outbox/job table if write volume or availability requirements justify it. Do not introduce distributed transactions merely to keep these two stores synchronized.

## Local configuration

- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: PostgreSQL connection.
- `TDB2_LOCATION`: persistent TDB2 directory (default `./data/tdb2`).
- Flyway migrations: `backend/src/main/resources/db/migration`.

## Published versions

A publish request locks the workspace row with a PostgreSQL pessimistic write lock, reads the current UOM draft, serializes it through the Jena engine adapter, and inserts a new `ontology_version` row. The version number is monotonically incremented per ontology while holding that lock. The row contains both the UOM JSON and Turtle output so historical snapshots can be read/exported without depending on the current draft or recompiling with a newer engine version.

The database enforces a unique `(ontology_id, version_number)` pair and rejects UPDATE/DELETE on published version rows. Corrections are represented by publishing a new version. Current API routes are:

- `POST /api/ontologies/{id}/versions` — publish a snapshot with a label.
- `GET /api/ontologies/{id}/versions` — list versions, newest first.
- `GET /api/ontologies/{id}/versions/{versionId}` — read a snapshot.
- `GET /api/ontologies/{id}/versions/{versionId}/export` — export the frozen Turtle.
