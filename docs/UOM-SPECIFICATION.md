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

Constraints and business rules are not introduced as generic OWL class/property fields in this increment.

- OWL/RDFS describe concepts, classification and semantic relationships.
- SHACL describes graph/data-shape constraints such as required values, cardinality and datatype.
- Business rules describe conditional business behavior and should be modeled separately (for example, a future Rule Model or DSL).

The next UOM increment will define a first-class constraint contract and its SHACL mapping. Rule execution remains a later Runtime capability.

## 5. Compatibility

The existing JSON properties and constructor signatures remain supported. Missing semantic metadata in older UOM JSON is normalized to empty strings and empty lists. Existing published snapshots remain readable.

This increment keeps the current single-superclass representation. Multiple inheritance requires a separate migration because it changes editor behavior, hierarchy validation and RDF import/export semantics.

## 6. Identity and validation

Class and property URIs are unique across the model. OStudio element IDs are also unique across classes and properties. Object property domains and ranges must resolve to concepts in the same UOM; datatype property ranges remain absolute datatype URIs.

## 7. Agent-facing usage

The Runtime will later expose concept search, concept detail, relationship navigation, constraint lookup and semantic-context assembly. Agents should receive a bounded, structured semantic context rather than being asked to interpret an entire Turtle document for every request.
