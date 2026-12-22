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

    @Test void acceptsAValidClassHierarchyAndProperties() {
        var asset = ontologyClass("asset", "Asset", null);
        var machine = ontologyClass("machine", "Machine", "Asset");
        var serialNumber = new OntologyProperty("serialNumber", NS + "serialNumber", "Serial number", "",
                PropertyKind.DATATYPE, machine.uri(), "http://www.w3.org/2001/XMLSchema#string");
        assertDoesNotThrow(() -> new OntologyModel(List.of(asset, machine), List.of(serialNumber)));
    }

    @Test void rejectsSelfReferencingSuperclass() {
        var asset = ontologyClass("asset", "Asset", "Asset");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of()));
    }

    @Test void rejectsIndirectSuperclassCycle() {
        var asset = ontologyClass("asset", "Asset", "Machine");
        var machine = ontologyClass("machine", "Machine", "Asset");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset, machine), List.of()));
    }

    @Test void rejectsUriSharedByClassAndProperty() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty("same-uri", asset.uri(), "Invalid reuse", "",
                PropertyKind.DATATYPE, asset.uri(), "http://www.w3.org/2001/XMLSchema#string");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of(property)));
    }

    @Test void rejectsPropertyDomainThatDoesNotExist() {
        var property = new OntologyProperty("serialNumber", NS + "serialNumber", "Serial number", "",
                PropertyKind.DATATYPE, NS + "MissingClass", "http://www.w3.org/2001/XMLSchema#string");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(), List.of(property)));
    }

    @Test void rejectsObjectPropertyRangeThatDoesNotExist() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty("locatedAt", NS + "locatedAt", "Located at", "",
                PropertyKind.OBJECT, asset.uri(), NS + "MissingClass");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of(property)));
    }

    @Test void rejectsInversePropertyThatDoesNotExist() {
        var domain = ontologyClass("a", "A", null); var range = ontologyClass("b", "B", null);
        var property = new OntologyProperty("p", NS + "p", "p", "", PropertyKind.OBJECT,
                domain.uri(), range.uri(), Set.of(), NS + "missing");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(domain, range), List.of(property)));
    }

    @Test void acceptsInversePropertyWithReversedDomainAndRange() {
        var asset = ontologyClass("asset", "Asset", null); var site = ontologyClass("site", "Site", null);
        var locatedAt = new OntologyProperty("locatedAt", NS + "locatedAt", "Located at", "",
                PropertyKind.OBJECT, asset.uri(), site.uri(), Set.of(), NS + "containsAsset");
        var containsAsset = new OntologyProperty("containsAsset", NS + "containsAsset", "Contains asset", "",
                PropertyKind.OBJECT, site.uri(), asset.uri());
        assertDoesNotThrow(() -> new OntologyModel(List.of(asset, site), List.of(locatedAt, containsAsset)));
    }

    @Test void allowsInversePropertiesWithoutForcingExactDomainRangeMirroring() {
        var asset = ontologyClass("asset", "Asset", null); var site = ontologyClass("site", "Site", null);
        var region = ontologyClass("region", "Region", null);
        var locatedAt = new OntologyProperty("locatedAt", NS + "locatedAt", "Located at", "",
                PropertyKind.OBJECT, asset.uri(), site.uri(), Set.of(), NS + "containsAsset");
        var containsAsset = new OntologyProperty("containsAsset", NS + "containsAsset", "Contains asset", "",
                PropertyKind.OBJECT, region.uri(), asset.uri());
        assertDoesNotThrow(() -> new OntologyModel(List.of(asset, site, region), List.of(locatedAt, containsAsset)));
    }

    @Test void rejectsMutuallyExclusivePropertyCharacteristics() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty("relatedTo", NS + "relatedTo", "Related to", "",
                PropertyKind.OBJECT, asset.uri(), asset.uri(),
                Set.of(PropertyCharacteristic.SYMMETRIC, PropertyCharacteristic.ASYMMETRIC), null);
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of(property)));
    }

    @Test void rejectsMutuallyExclusiveReflexivityCharacteristics() {
        var asset = ontologyClass("asset", "Asset", null);
        var property = new OntologyProperty("relatedTo", NS + "relatedTo", "Related to", "",
                PropertyKind.OBJECT, asset.uri(), asset.uri(),
                Set.of(PropertyCharacteristic.REFLEXIVE, PropertyCharacteristic.IRREFLEXIVE), null);
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of(property)));
    }

    @Test void rejectsDuplicateIdsAcrossClassesAndProperties() {
        var asset = ontologyClass("shared-id", "Asset", null);
        var code = new OntologyProperty("shared-id", NS + "code", "Code", "",
                PropertyKind.DATATYPE, asset.uri(), "http://www.w3.org/2001/XMLSchema#string");
        assertThrows(IllegalArgumentException.class, () -> new OntologyModel(List.of(asset), List.of(code)));
    }

    @Test void normalizesSemanticMetadataAndRemovesDuplicateSynonyms() {
        var asset = new OntologyClass("asset", NS + "Asset", "Asset", "", null,
                " A managed resource ", List.of("Machine", " Machine ", "Equipment"), " Production ", List.of(" Example "));
        assertDoesNotThrow(() -> new OntologyModel(List.of(asset), List.of()));
        org.junit.jupiter.api.Assertions.assertEquals(List.of("Machine", "Equipment"), asset.synonyms());
        org.junit.jupiter.api.Assertions.assertEquals("A managed resource", asset.definition());
        org.junit.jupiter.api.Assertions.assertEquals("Production", asset.scope());
    }
}
