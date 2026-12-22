# Ontology review workflow

## Lifecycle

The current draft follows this state machine:

- `DRAFT` → `IN_REVIEW`: submit the current saved UOM for review.
- `IN_REVIEW` → `APPROVED`: reviewer approves the draft.
- `IN_REVIEW` → `REJECTED`: reviewer rejects the draft with a required reason.
- `REJECTED` → `IN_REVIEW`: author resubmits after making corrections.
- `APPROVED` → publish: publishing creates an immutable version snapshot and returns the workspace to `DRAFT`.

Any actual UOM content change while the workspace is not in `DRAFT` invalidates the previous review decision and resets the workflow to `DRAFT`. A no-op save does not invalidate approval.

## API

- `GET /api/ontologies/{id}/workflow`
- `POST /api/ontologies/{id}/workflow/submit`
- `POST /api/ontologies/{id}/workflow/review` with `{"approved":true,"comment":"..." }` or `{"approved":false,"comment":"Reason"}`
- `POST /api/ontologies/{id}/versions` is accepted only after approval.

Flyway migration `V3__add_ontology_review_workflow.sql` adds workflow state and timestamps. Existing workspaces migrate as `DRAFT`.

## Current security boundary

This is a workflow MVP, not a security boundary. Authentication, role-based authorization, reviewer/author separation, and durable per-action audit history are not implemented yet. The review endpoints must remain behind a trusted network boundary until the identity and authorization layer is delivered. The next governance increment should add identities, roles, audit events, and enforce reviewer permissions server-side.
