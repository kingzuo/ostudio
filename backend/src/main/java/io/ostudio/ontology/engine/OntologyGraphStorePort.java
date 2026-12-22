package io.ostudio.ontology.engine;

import java.util.UUID;

/** Persistent RDF graph projection. PostgreSQL/UOM remains the source of truth for drafts. */
public interface OntologyGraphStorePort {
 void replaceGraph(UUID ontologyId,String turtle);
 String readGraph(UUID ontologyId);
 default void removeGraph(UUID ontologyId) {}
}
