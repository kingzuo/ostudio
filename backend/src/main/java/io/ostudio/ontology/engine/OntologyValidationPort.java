package io.ostudio.ontology.engine;

public interface OntologyValidationPort {
 ShaclValidationResult validate(String shapesTurtle,String dataTurtle);
}
