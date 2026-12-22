package io.ostudio.ontology.engine;
import io.ostudio.ontology.domain.OntologyDefinition;
import io.ostudio.ontology.domain.OntologyModel;
import java.util.List;
/** Semantic engine boundary; application code must not depend on Jena APIs. */
public interface OntologyEnginePort {
 String exportTurtle(OntologyDefinition ontology);
 String exportTurtle(OntologyDefinition ontology, OntologyModel model);
 OntologyModel importTurtle(OntologyDefinition ontology, String turtle);
 /** Combines RDF graphs without changing their source snapshots. */
 String composeTurtle(List<String> turtleDocuments);
}
