# UOM Semantic Model Specification V1.0

## 1. Purpose

The Unified Ontology Model (UOM) is OStudio's canonical, engine-independent representation of enterprise business semantics. Its primary purpose is to let people define business meaning precisely and let downstream applications and AI agents retrieve that meaning as structured context.

UOM is not a DDD implementation profile. Aggregate, Entity, Value Object, Domain Event and similar tactical patterns are not mandatory UOM element types.

## 2. Semantic elements in this increment

### Concept

A Concept represents a business notion in the enterprise. In the current implementation it is represented by `OntologyClass`.

- `id`: stable OStudio identifier.
- `uri`: globally identifiable semantic identifier.
- `label`: preferred human-readable name.
- `comment`: supplementary description.
- `definition`: precise meaning of the concept.
- `synonyms`: alternative names used by people and source systems.
- `scope`: boundary or applicability context.
- `examples`: illustrative examples that disambiguate intended meaning.
- `superClassUri`: one parent concept in this iteration.

### Attribute and Relationship

Both are represented by `OntologyProperty`. `DATATYPE` represents an attribute whose range is a datatype URI. `OBJECT` represents a relationship whose range is another concept URI.

Both property kinds may carry definition, synonyms, scope and examples. Domain, range, inverse and OWL characteristics retain their existing semantics.

## 3. RDF/OWL mapping

UOM remains authoritative. The Jena adapter maps the current semantic metadata to standard SKOS annotation properties:

| UOM field | RDF predicate |
|---|---|
| definition | `skos:definition` |
| synonyms | `skos:altLabel` |
| scope | `skos:scopeNote` |
| examples | `skos:example` |
| label | `rdfs:label` |
| comment | `rdfs:comment` |

These annotations are available on both classes and properties. The adapter must preserve them on supported Turtle import/export round trips.

This mapping is intentionally an interoperable annotation layer. It does not claim that all UOM capabilities are reducible to OWL axioms.

## 4. Constraints and rules

Constraints are first-class UOM elements represented by `OntologyConstraint`. They are stored in the canonical model JSON, included in immutable version snapshots, compared during version diff, and restored with the rest of the model.

A Constraint V1 definition contains:

- `id` and `uri`: OStudio identity and global semantic identity.
- `label` and `definition`: human-readable name and business meaning.
- `targetClassUri` and `targetPropertyUri`: the class/property pair the constraint applies to.
- `kind`: one of REQUIRED, MIN_COUNT, MAX_COUNT, DATATYPE, CLASS, PATTERN, MIN_LENGTH, MAX_LENGTH, MIN_INCLUSIVE or MAX_INCLUSIVE.
- `severity`: INFO, WARNING or VIOLATION.
- `parameters`: portable string-valued operator parameters.
- `message` and `examples`: violation explanation and illustrative examples.

Constraint V1 intentionally targets a property on its declared domain class. Class-level logical constraints, cross-property expressions, SPARQL constraints and business action rules are outside this increment.

The Jena adapter projects UOM constraints into SHACL NodeShapes and PropertyShapes. It does not make SHACL the canonical model: UOM remains authoritative. The generated shapes can be exported at `GET /api/ontologies/{id}/constraints/shapes` and used directly by the managed validation endpoint `POST /api/ontologies/{id}/validate-uom` with a `dataTurtle` payload.

- OWL/RDFS describe concepts, classification and semantic relationships.
- SHACL describes graph/data-shape constraints such as required values, cardinality and datatype.
- Business rules describe conditional business behavior and should be modeled separately (for example, a future Rule Model or DSL).

The existing free-form SHACL validation endpoint remains available for advanced users. Generated SHACL is a projection of the managed UOM constraint definitions, not a replacement for the canonical model.

## 5. Compatibility

The existing JSON properties and constructor signatures remain supported. Missing semantic metadata in older UOM JSON is normalized to empty strings and empty lists. Existing published snapshots remain readable.

This increment keeps the current single-superclass representation. Multiple inheritance requires a separate migration because it changes editor behavior, hierarchy validation and RDF import/export semantics.

## 6. Identity and validation

Class and property URIs are unique across the model. OStudio element IDs are also unique across classes and properties. Object property domains and ranges must resolve to concepts in the same UOM; datatype property ranges remain absolute datatype URIs.

## 7. Agent-facing usage

The Runtime will later expose concept search, concept detail, relationship navigation, constraint lookup and semantic-context assembly. Agents should receive a bounded, structured semantic context rather than being asked to interpret an entire Turtle document for every request.
