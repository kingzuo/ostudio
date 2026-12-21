package io.ostudio.ontology.engine;
import io.ostudio.ontology.domain.OntologyDefinition;
/** Semantic engine boundary; application code must not depend on Jena APIs. */
public interface OntologyEnginePort { String exportTurtle(OntologyDefinition ontology); }
