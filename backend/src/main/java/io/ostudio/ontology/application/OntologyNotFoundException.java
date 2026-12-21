package io.ostudio.ontology.application;
import java.util.UUID;
public class OntologyNotFoundException extends RuntimeException { public OntologyNotFoundException(UUID id) { super("Ontology not found: "+id); } }
