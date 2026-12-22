package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.*;
import io.ostudio.ontology.domain.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UomConstraintShaclAdapterTest {
    private static final String NS = "https://example.org/asset#";

    @Test void convertsRequiredAndPatternConstraintsIntoExecutableShapes() {
        var asset = new OntologyClass("asset", NS + "Asset", "Asset", "", null);
        var code = new OntologyProperty("code", NS + "code", "Code", "", PropertyKind.DATATYPE,
                asset.uri(), "http://www.w3.org/2001/XMLSchema#string");
        var required = new OntologyConstraint("required", NS + "required", "Code required", "",
                asset.uri(), code.uri(), ConstraintKind.REQUIRED, ConstraintSeverity.VIOLATION,
                Map.of(), "Code is required", List.of());
        var pattern = new OntologyConstraint("pattern", NS + "pattern", "Code format", "",
                asset.uri(), code.uri(), ConstraintKind.PATTERN, ConstraintSeverity.WARNING,
                Map.of("pattern", "^[A-Z]-[0-9]+$"), "Code format is invalid", List.of());
        var uom = new OntologyModel(List.of(asset), List.of(code), List.of(required, pattern));
        var adapter = new UomConstraintShaclAdapter();
        var shapes = adapter.toShapesTurtle(uom);
        var validator = new JenaShaclValidationAdapter();

        var invalid = validator.validate(shapes, "@prefix ex: <https://example.org/asset#> . ex:a a ex:Asset ; ex:code \"bad\" .");
        assertFalse(invalid.conforms());
        var valid = validator.validate(shapes, "@prefix ex: <https://example.org/asset#> . ex:a a ex:Asset ; ex:code \"A-123\" .");
        assertTrue(valid.conforms());
    }
}
