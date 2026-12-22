package io.ostudio.ontology.engine;

/** Runtime reasoning boundary; application code consumes platform-owned result types. */
public interface OntologyReasoningPort {
    ReasoningResult reasonRdfs(String schemaTurtle, String dataTurtle);
}
