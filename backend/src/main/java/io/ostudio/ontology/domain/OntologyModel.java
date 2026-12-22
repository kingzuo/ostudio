package io.ostudio.ontology.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable Unified Ontology Model (UOM).
 *
 * <p>This type deliberately contains no Apache Jena classes. It is the platform's
 * canonical editing model and is validated before it reaches a semantic adapter.</p>
 */
public record OntologyModel(List<OntologyClass> classes, List<OntologyProperty> properties) {
    public OntologyModel {
        classes = List.copyOf(Objects.requireNonNullElse(classes, List.of()));
        properties = List.copyOf(Objects.requireNonNullElse(properties, List.of()));

        unique(classes.stream().map(OntologyClass::uri).toList(), "class URI");
        unique(properties.stream().map(OntologyProperty::uri).toList(), "property URI");

        Set<String> allUris = new HashSet<>();
        classes.forEach(item -> allUris.add(item.uri()));
        for (OntologyProperty property : properties) {
            if (!allUris.add(property.uri())) {
                throw new IllegalArgumentException("URI is used by more than one ontology element: " + property.uri());
            }
        }

        Map<String, OntologyClass> classesByUri = new HashMap<>();
        classes.forEach(item -> classesByUri.put(item.uri(), item));

        for (OntologyClass ontologyClass : classes) {
            String parentUri = ontologyClass.superClassUri();
            if (parentUri != null && !classesByUri.containsKey(parentUri)) {
                throw new IllegalArgumentException("Unknown superclass URI: " + parentUri);
            }
        }
        validateAcyclicHierarchy(classesByUri);

        Map<String, OntologyProperty> propertiesByUri = new HashMap<>();
        properties.forEach(property -> propertiesByUri.put(property.uri(), property));
        for (OntologyProperty property : properties) {
            if (!classesByUri.containsKey(property.domainUri())) {
                throw new IllegalArgumentException("Property domain must reference a class: " + property.domainUri());
            }
            if (property.kind() == PropertyKind.OBJECT && !classesByUri.containsKey(property.rangeUri())) {
                throw new IllegalArgumentException("Object property range must reference a class: " + property.rangeUri());
            }
            if (property.inverseOfUri() != null) {
                OntologyProperty inverse = propertiesByUri.get(property.inverseOfUri());
                if (property.uri().equals(property.inverseOfUri()) || inverse == null || inverse.kind() != PropertyKind.OBJECT) {
                    throw new IllegalArgumentException("Inverse property must reference another object property: " + property.inverseOfUri());
                }
                if (!property.domainUri().equals(inverse.rangeUri())
                        || !property.rangeUri().equals(inverse.domainUri())) {
                    throw new IllegalArgumentException("Inverse property domain/range must be reversed: "
                            + property.uri() + " -> " + inverse.uri());
                }
            }
            Set<PropertyCharacteristic> characteristics = property.characteristics();
            if (characteristics.contains(PropertyCharacteristic.SYMMETRIC)
                    && characteristics.contains(PropertyCharacteristic.ASYMMETRIC)) {
                throw new IllegalArgumentException("A property cannot be both SYMMETRIC and ASYMMETRIC: " + property.uri());
            }
            if (characteristics.contains(PropertyCharacteristic.REFLEXIVE)
                    && characteristics.contains(PropertyCharacteristic.IRREFLEXIVE)) {
                throw new IllegalArgumentException("A property cannot be both REFLEXIVE and IRREFLEXIVE: " + property.uri());
            }
        }
    }

    public static OntologyModel empty() {
        return new OntologyModel(List.of(), List.of());
    }

    private static void unique(List<String> values, String name) {
        if (values.stream().distinct().count() != values.size()) {
            throw new IllegalArgumentException("Duplicate " + name);
        }
    }

    private static void validateAcyclicHierarchy(Map<String, OntologyClass> classesByUri) {
        Set<String> completed = new HashSet<>();
        for (String start : classesByUri.keySet()) {
            Set<String> path = new HashSet<>();
            String current = start;
            while (current != null && !completed.contains(current)) {
                if (!path.add(current)) {
                    throw new IllegalArgumentException("Cyclic class hierarchy detected at: " + current);
                }
                OntologyClass item = classesByUri.get(current);
                current = item == null ? null : item.superClassUri();
            }
            completed.addAll(path);
        }
    }
}
