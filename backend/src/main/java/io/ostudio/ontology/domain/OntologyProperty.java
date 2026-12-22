package io.ostudio.ontology.domain;

import java.util.List;
import java.util.Set;

public record OntologyProperty(
        String id,
        String uri,
        String label,
        String comment,
        PropertyKind kind,
        String domainUri,
        String rangeUri,
        Set<PropertyCharacteristic> characteristics,
        String inverseOfUri,
        String definition,
        List<String> synonyms,
        String scope,
        List<String> examples) {
    public OntologyProperty {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
        requireUri(uri, "uri");
        if (label == null || label.isBlank()) throw new IllegalArgumentException("label is required");
        if (kind == null) throw new IllegalArgumentException("kind is required");
        requireUri(domainUri, "domainUri");
        requireUri(rangeUri, "rangeUri");
        comment = comment == null ? "" : comment;
        characteristics = characteristics == null ? Set.of() : Set.copyOf(characteristics);
        if (kind == PropertyKind.DATATYPE && characteristics.stream().anyMatch(c -> c != PropertyCharacteristic.FUNCTIONAL))
            throw new IllegalArgumentException("Only FUNCTIONAL is supported for datatype properties");
        if (inverseOfUri != null && kind != PropertyKind.OBJECT)
            throw new IllegalArgumentException("Only object properties can define inverse properties");
        if (inverseOfUri != null) requireUri(inverseOfUri, "inverseOfUri");
        definition = normalize(definition);
        scope = normalize(scope);
        synonyms = normalizeList(synonyms);
        examples = normalizeList(examples);
    }

    /** Backward-compatible constructor for the original complete property shape. */
    public OntologyProperty(String id, String uri, String label, String comment, PropertyKind kind,
            String domainUri, String rangeUri, Set<PropertyCharacteristic> characteristics, String inverseOfUri) {
        this(id, uri, label, comment, kind, domainUri, rangeUri, characteristics, inverseOfUri,
                "", List.of(), "", List.of());
    }

    public OntologyProperty(String id, String uri, String label, String comment, PropertyKind kind,
            String domainUri, String rangeUri) {
        this(id, uri, label, comment, kind, domainUri, rangeUri, Set.of(), null,
                "", List.of(), "", List.of());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<String> normalizeList(List<String> values) {
        if (values == null) return List.of();
        return values.stream().filter(value -> value != null && !value.isBlank()).map(String::trim).distinct().toList();
    }

    private static void requireUri(String value, String field) {
        try {
            if (value == null || !java.net.URI.create(value).isAbsolute()) throw new IllegalArgumentException();
        } catch (Exception e) {
            throw new IllegalArgumentException(field + " must be an absolute URI", e);
        }
    }
}
