package io.ostudio.ontology.engine;

import java.util.List;

/** RDFS closure result. Statements contains inferred statements only. */
public record ReasoningResult(long assertedStatementCount, long inferredStatementCount, List<ReasonedStatement> statements) {
    public ReasoningResult {
        statements = List.copyOf(statements == null ? List.of() : statements);
        if (inferredStatementCount != statements.size()) throw new IllegalArgumentException("inferredStatementCount must match statements size");
    }
}
