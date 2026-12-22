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

## Security and audit

Authentication, role-based authorization, user administration and durable audit events are present in the current MVP. Review endpoints use authenticated identities and the service enforces submitter/reviewer separation. This is an evolving governance implementation; deployment-specific authorization policies and operational hardening still require review.
