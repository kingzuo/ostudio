package io.ostudio.ontology.domain;

import java.util.UUID;

public class OntologyVersionNotFoundException extends RuntimeException {
 public OntologyVersionNotFoundException(UUID id){super("Ontology version not found: "+id);}
}
