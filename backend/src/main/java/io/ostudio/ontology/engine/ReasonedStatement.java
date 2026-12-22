package io.ostudio.ontology.engine;

/** A statement derived by the reasoner and absent from the asserted graph. */
public record ReasonedStatement(String subject, String predicate, String object, String objectType, String datatype, String language) {}
