# Semantic Query Runtime V1

## Purpose

Semantic Query Runtime exposes canonical UOM as a bounded, engine-independent contract for applications and AI agents. Callers query business meaning through OStudio APIs instead of downloading and interpreting an entire Turtle document.

## Query capabilities

- **Concept search**: lexical search over preferred labels, synonyms, definitions, scope notes, examples and comments. Results include deterministic relevance scores and matched fields.
- **Concept detail**: retrieve a concept, its immediate superclass/subclasses, attached properties and class-targeted constraints.
- **Property navigation**: retrieve outgoing attributes/relationships and incoming object relationships for a concept.
- **Constraint lookup**: retrieve managed UOM constraints by concept and/or property URI. SHACL remains an execution projection, not the query contract.
- **Semantic context**: assemble a bounded set of concepts, properties and constraints for a natural-language query or explicit concept URI seeds.

## API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/ontologies/{id}/semantic/concepts/search?q=customer&limit=10` | Search concepts |
| GET | `/api/ontologies/{id}/semantic/concepts/detail?uri={absoluteUri}` | Concept detail |
| GET | `/api/ontologies/{id}/semantic/concepts/properties?uri={absoluteUri}` | Property navigation |
| GET | `/api/ontologies/{id}/semantic/concepts/constraints?uri={classUri}&propertyUri={propertyUri}` | Constraint lookup |
| POST | `/api/ontologies/{id}/semantic/context` | Build Agent context |

URIs are query parameters rather than path segments so arbitrary absolute URI paths can be passed without path-encoding ambiguity.

## Context request

```json
{
  "query": "What types of customers exist and how are they related to orders?",
  "conceptUris": [],
  "maxDepth": 2,
  "maxConcepts": 20
}
```

A request must contain a non-empty query or at least one known concept URI. Depth is capped at 3 and concept count at 50. Defaults are depth 1 and 12 concepts. Explicit URI seeds take precedence over lexical query expansion.

The response includes ontology identity, query, latest published version summary (if one exists), selected concepts, relevant properties, applicable constraints and a truncation indicator. It contains semantic definitions, not live business instance data.

## Design boundaries

- PostgreSQL-backed UOM JSON remains the source of truth for semantic query results.
- Runtime contracts do not expose Jena `Model`, RDF `Resource` or SPARQL result types.
- V1 search is lexical and deterministic; vector/embedding retrieval is a future extension.
- V1 context is a bounded semantic neighborhood, not a general-purpose reasoning engine.
- Database/API source mapping, instance-data retrieval, business-rule execution and MCP transport are not included in this increment.
- Published version metadata is attached to context so consumers can identify the semantic release used.
