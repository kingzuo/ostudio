package io.ostudio.ontology.domain;

public record OntologyVersionSnapshot(OntologyVersionSummary version, OntologyModel model,
                                      String dependencyManifestJson) {
    public OntologyVersionSnapshot(OntologyVersionSummary version, OntologyModel model) {
        this(version, model, "[]");
    }
}
