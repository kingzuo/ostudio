package io.ostudio.ontology.domain;

import java.util.List;
import java.util.UUID;

public record OntologyDependencyGraph(List<Node> nodes, List<Edge> edges) {
    public record Node(UUID id, String name, String namespace) {}
    public record Edge(UUID sourceOntologyId, UUID targetOntologyId,
                       OntologyDependencyType dependencyType, UUID lockedVersionId,
                       Integer lockedVersionNumber) {}
}
