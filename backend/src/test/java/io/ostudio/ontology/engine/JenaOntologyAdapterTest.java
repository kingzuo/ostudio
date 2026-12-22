package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;
import io.ostudio.ontology.domain.*;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JenaOntologyAdapterTest {
 private final JenaOntologyAdapter adapter=new JenaOntologyAdapter();
 @Test void exportsOntologyAsTurtle(){var item=new OntologyDefinition(UUID.randomUUID(),"Asset","https://example.org/asset#","Asset ontology");var turtle=adapter.exportTurtle(item);assertTrue(turtle.contains("owl:Ontology"));assertTrue(turtle.contains("Asset"));}
 @Test void exportsUomClassesAndBothPropertyKinds(){
  var ontology=new OntologyDefinition(UUID.randomUUID(),"Manufacturing","https://example.org/manufacturing#","Manufacturing ontology");
  var asset=new OntologyClass("asset","https://example.org/manufacturing#Asset","Asset","Managed asset",null);
  var site=new OntologyClass("site","https://example.org/manufacturing#Site","Site","",null);
  var code=new OntologyProperty("code","https://example.org/manufacturing#assetCode","asset code","",PropertyKind.DATATYPE,asset.uri(),"http://www.w3.org/2001/XMLSchema#string");
  var location=new OntologyProperty("location","https://example.org/manufacturing#locatedAt","located at","",PropertyKind.OBJECT,asset.uri(),site.uri());
  var turtle=adapter.exportTurtle(ontology,new OntologyModel(List.of(asset,site),List.of(code,location)));
  assertTrue(turtle.contains("owl:Class"));assertTrue(turtle.contains("owl:DatatypeProperty"));assertTrue(turtle.contains("owl:ObjectProperty"));assertTrue(turtle.contains("assetCode"));assertTrue(turtle.contains("locatedAt"));
 }
}
