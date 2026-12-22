package io.ostudio.ontology.domain;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

/**
 * Engine-independent business constraint. Parameters are string-valued so the
 * UOM JSON contract remains portable; the SHACL adapter performs typed conversion.
 */
public record OntologyConstraint(
        String id,
        String uri,
        String label,
        String definition,
        String targetClassUri,
        String targetPropertyUri,
        ConstraintKind kind,
        ConstraintSeverity severity,
        Map<String, String> parameters,
        String message,
        java.util.List<String> examples) {

    public OntologyConstraint {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("constraint id is required");
        requireUri(uri, "constraint uri");
        if (label == null || label.isBlank()) throw new IllegalArgumentException("constraint label is required");
        requireUri(targetClassUri, "targetClassUri");
        if (targetPropertyUri != null && !targetPropertyUri.isBlank()) requireUri(targetPropertyUri, "targetPropertyUri");
        else throw new IllegalArgumentException("targetPropertyUri is required in Constraint V1");
        Objects.requireNonNull(kind, "constraint kind is required");
        severity = severity == null ? ConstraintSeverity.VIOLATION : severity;
        definition = normalize(definition);
        message = normalize(message);
        parameters = parameters == null ? Map.of() : parameters.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue() == null ? "" : entry.getValue().trim()));
        examples = examples == null ? java.util.List.of() : examples.stream()
                .filter(value -> value != null && !value.isBlank()).map(String::trim).distinct().toList();
        validateParameters(kind, parameters);
    }

    private static void validateParameters(ConstraintKind kind, Map<String, String> parameters) {
        String value;
        switch (kind) {
            case REQUIRED -> { }
            case MIN_COUNT -> positiveInteger(parameters, "value");
            case MAX_COUNT -> positiveInteger(parameters, "value");
            case DATATYPE -> requireUri(parameters.get("datatypeUri"), "parameters.datatypeUri");
            case CLASS -> requireUri(parameters.get("classUri"), "parameters.classUri");
            case PATTERN -> {
                value = required(parameters, "pattern");
                try { java.util.regex.Pattern.compile(value); }
                catch (java.util.regex.PatternSyntaxException ex) { throw new IllegalArgumentException("Invalid constraint pattern", ex); }
            }
            case MIN_LENGTH, MAX_LENGTH -> positiveInteger(parameters, "value");
            case MIN_INCLUSIVE, MAX_INCLUSIVE -> {
                value = required(parameters, "value");
                try { new java.math.BigDecimal(value); }
                catch (NumberFormatException ex) { throw new IllegalArgumentException("Constraint value must be numeric: " + value, ex); }
            }
        }
    }

    private static void positiveInteger(Map<String, String> parameters, String key) {
        String value = required(parameters, key);
        try {
            if (Integer.parseInt(value) < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Constraint parameter " + key + " must be a non-negative integer", ex);
        }
    }

    private static String required(Map<String, String> parameters, String key) {
        String value = parameters.get(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Constraint parameter is required: " + key);
        return value.trim();
    }

    private static String normalize(String value) { return value == null ? "" : value.trim(); }

    private static void requireUri(String value, String field) {
        try {
            if (value == null || !URI.create(value).isAbsolute()) throw new IllegalArgumentException();
        } catch (Exception ex) {
            throw new IllegalArgumentException(field + " must be an absolute URI", ex);
        }
    }
}
