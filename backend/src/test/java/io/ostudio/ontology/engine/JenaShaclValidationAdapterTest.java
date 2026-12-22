package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class JenaShaclValidationAdapterTest {
 private final JenaShaclValidationAdapter adapter=new JenaShaclValidationAdapter();
 private static final String SHAPES="""
  @prefix sh: <http://www.w3.org/ns/shacl#> .
  @prefix ex: <https://example.org/> .
  @prefix xsd: <http://www.w3.org/2001/XMLSchema#> .
  ex:PersonShape a sh:NodeShape ; sh:targetClass ex:Person ;
    sh:property [ sh:path ex:name ; sh:minCount 1 ; sh:datatype xsd:string ] .
  """;
 @Test void reportsConformingData(){
  String data="@prefix ex: <https://example.org/> .\nex:alice a ex:Person ; ex:name \"Alice\" .";
  var result=adapter.validate(SHAPES,data);assertTrue(result.conforms());assertTrue(result.reportTurtle().contains("ValidationReport"));
 }
 @Test void reportsMissingRequiredProperty(){
  String data="""
   @prefix ex: <https://example.org/> .
   ex:alice a ex:Person .
   """;
  var result=adapter.validate(SHAPES,data);assertFalse(result.conforms());assertTrue(result.reportTurtle().contains("ValidationResult"));
 }
}
