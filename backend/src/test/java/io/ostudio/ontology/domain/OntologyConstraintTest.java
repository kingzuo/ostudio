package io.ostudio.ontology.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OntologyConstraintTest {
    private static final String NS = "https://example.org/asset#";

    @Test void acceptsValidRequiredConstraintAndLegacyModelConstructor() {
        var asset = new OntologyClass("asset", NS + "Asset", "Asset", "", null);
        var code = new OntologyProperty("code", NS + "code", "Code", "", PropertyKind.DATATYPE,
                asset.uri(), "http://www.w3.org/2001/XMLSchema#string");
        var required = new OntologyConstraint("code-required", NS + "codeRequired", "Asset code is required",
                "Every asset must have a code", asset.uri(), code.uri(), ConstraintKind.REQUIRED,
                ConstraintSeverity.VIOLATION, Map.of(), "Asset code is required", List.of("A-001"));
        var model = new OntologyModel(List.of(asset), List.of(code), List.of(required));
        assertEquals(1, model.constraints().size());
        assertDoesNotThrow(() -> new OntologyModel(List.of(asset), List.of(code)));
    }

    @Test void rejectsConstraintWithUnknownTargetProperty() {
        var asset = new OntologyClass("asset", NS + "Asset", "Asset", "", null);
        var constraint = new OntologyConstraint("required", NS + "required", "Required",
                "", asset.uri(), NS + "missing", ConstraintKind.REQUIRED, ConstraintSeverity.VIOLATION,
                Map.of(), "", List.of());
        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(asset), List.of(), List.of(constraint)));
    }

    @Test void validatesOperatorParameters() {
        assertThrows(IllegalArgumentException.class, () -> new OntologyConstraint("c", NS + "c", "C",
                "", NS + "Asset", NS + "code", ConstraintKind.MIN_COUNT, null, Map.of(), "", List.of()));
        assertThrows(IllegalArgumentException.class, () -> new OntologyConstraint("c", NS + "c", "C",
                "", NS + "Asset", NS + "code", ConstraintKind.PATTERN, null,
                Map.of("pattern", "["), "", List.of()));
    }
}
