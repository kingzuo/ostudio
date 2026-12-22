package io.ostudio.ontology.domain;

import java.util.List;

/** Structural comparison between two immutable UOM snapshots. */
public record OntologyVersionComparison(
    OntologyVersionSummary fromVersion,
    OntologyVersionSummary toVersion,
    List<Change<OntologyClass>> classChanges,
    List<Change<OntologyProperty>> propertyChanges,
    List<Change<OntologyConstraint>> constraintChanges
) {
    public enum ChangeType { ADDED, REMOVED, MODIFIED }
    public record Change<T>(ChangeType type, T before, T after) {}
}
