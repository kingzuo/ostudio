package io.ostudio.ontology.domain;

/** Structural constraint operators supported by the UOM V1 SHACL adapter. */
public enum ConstraintKind {
    REQUIRED,
    MIN_COUNT,
    MAX_COUNT,
    DATATYPE,
    CLASS,
    PATTERN,
    MIN_LENGTH,
    MAX_LENGTH,
    MIN_INCLUSIVE,
    MAX_INCLUSIVE
}
