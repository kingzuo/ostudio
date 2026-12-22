package io.ostudio.ontology.domain;

import java.time.Instant;
import java.util.UUID;

public record OntologyDependencyView(
    UUID id,
    UUID sourceOntologyId,
    UUID targetOntologyId,
    String targetOntologyName,
    String targetNamespace,
    OntologyDependencyType dependencyType,
    UUID lockedVersionId,
    Integer lockedVersionNumber,
    String namespacePrefix,
    Instant createdAt,
    Instant updatedAt
) {}
