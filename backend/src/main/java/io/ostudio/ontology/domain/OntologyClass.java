package io.ostudio.ontology.domain;

import java.util.List;

public record OntologyClass(
        String id,
        String uri,
        String label,
        String comment,
        String superClassUri,
        String definition,
        List<String> synonyms,
        String scope,
        List<String> examples) {
    public OntologyClass {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
        requireUri(uri, "uri");
        if (label == null || label.isBlank()) throw new IllegalArgumentException("label is required");
        comment = comment == null ? "" : comment;
        if (superClassUri != null && !superClassUri.isBlank()) requireUri(superClassUri, "superClassUri");
        else superClassUri = null;
        definition = normalize(definition);
        scope = normalize(scope);
        synonyms = normalizeList(synonyms);
        examples = normalizeList(examples);
    }

    /** Backward-compatible constructor for UOM documents created before semantic metadata was added. */
    public OntologyClass(String id, String uri, String label, String comment, String superClassUri) {
        this(id, uri, label, comment, superClassUri, "", List.of(), "", List.of());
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
