package io.ostudio.ontology.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyModelValidationTest {
    private static final String NS = "https://example.org/asset#";

    private OntologyClass ontologyClass(String id, String name, String parent) {
        return new OntologyClass(id, NS + name, name, "", parent == null ? null : NS + parent);
    }

    @Test
    void acceptsAValidClassHierarchyAndProperties() {
        var asset = ontologyClass("asset", "Asset", null);
        var machine = ontologyClass("machine", "Machine", "Asset");
        var serialNumber = new OntologyProperty(
                "serialNumber", NS + "serialNumber", "Serial number", "",
                PropertyKind.DATATYPE, machine.uri(),
                "http://www.w3.org/2001/XMLSchema#string");

        assertDoesNotThrow(() -> new OntologyModel(List.of(asset, machine), List.of(serialNumber)));
    }

    @Test
    void rejectsSelfReferencingSuperclass() {
        var asset = ontologyClass("asset", "Asset", "Asset");

        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(asset), List.of()));
    }

    @Test
    void rejectsIndirectSuperclassCycle() {
        var asset = ontologyClass("asset", "Asset", "Machine");
        var machine = ontologyClass("machine", "Machine", "Asset");

        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(asset, machine), List.of()));
    }

    @Test
    void rejectsUriSharedByClassAndProperty() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty(
                "same-uri", asset.uri(), "Invalid reuse", "",
                PropertyKind.DATATYPE, asset.uri(),
                "http://www.w3.org/2001/XMLSchema#string");

        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(asset), List.of(property)));
    }

    @Test
    void rejectsPropertyDomainThatDoesNotExist() {
        var property = new OntologyProperty(
                "serialNumber", NS + "serialNumber", "Serial number", "",
                PropertyKind.DATATYPE, NS + "MissingClass",
                "http://www.w3.org/2001/XMLSchema#string");

        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(), List.of(property)));
    }

    @Test
    void rejectsObjectPropertyRangeThatDoesNotExist() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty(
                "locatedAt", NS + "locatedAt", "Located at", "",
                PropertyKind.OBJECT, asset.uri(), NS + "MissingClass");

        assertThrows(IllegalArgumentException.class,
                () -> new OntologyModel(List.of(asset), List.of(property)));
    }
    @Test
    void rejectsInversePropertyThatDoesNotExist() {
        var domain = ontologyClass("a", "A", null);
        var range = ontologyClass("b", "B", null);
        var property = new OntologyProperty("p", NS + "p", "p", "", PropertyKind.OBJECT,
                domain.uri(), range.uri(), Set.of(), NS + "missing");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(domain, range), List.of(property)));
    }
}
