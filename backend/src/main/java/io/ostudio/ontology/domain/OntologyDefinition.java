package io.ostudio.ontology.domain;
import java.util.UUID;
public record OntologyDefinition(UUID id,String name,String namespace,String description) {
 public OntologyDefinition { if(id==null) throw new IllegalArgumentException("id is required"); if(name==null||name.isBlank()) throw new IllegalArgumentException("name is required"); if(namespace==null||namespace.isBlank()) throw new IllegalArgumentException("namespace is required"); }
}
