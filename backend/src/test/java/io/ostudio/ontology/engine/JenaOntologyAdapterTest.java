package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;
import io.ostudio.ontology.domain.*;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.Lang;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.OWL;

class JenaOntologyAdapterTest {
 private final JenaOntologyAdapter adapter=new JenaOntologyAdapter();

 @Test void composesIndependentTurtleGraphsWithoutLosingTriples() {
  String upstream="@prefix core: <https://example.org/core#> . core:Asset a <http://www.w3.org/2002/07/owl#Class> .";
  String downstream="@prefix app: <https://example.org/app#> . app:Inspection a <http://www.w3.org/2002/07/owl#Class> . app:Inspection app:inspects <https://example.org/core#Asset> .";
  String composed=adapter.composeTurtle(List.of(upstream,downstream));
  Model parsed=ModelFactory.createDefaultModel();
  try {
   RDFDataMgr.read(parsed,new ByteArrayInputStream(composed.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
   var asset=parsed.createResource("https://example.org/core#Asset");
   var inspection=parsed.createResource("https://example.org/app#Inspection");
   var inspects=parsed.createProperty("https://example.org/app#inspects");
   assertTrue(parsed.contains(asset,RDF.type,OWL.Class));
   assertTrue(parsed.contains(inspection,RDF.type,OWL.Class));
   assertTrue(parsed.contains(inspection,inspects,asset));
  } finally {parsed.close();}
 }

 @Test void exportsOntologyAsTurtle(){
  var item=new OntologyDefinition(UUID.randomUUID(),"Asset","https://example.org/asset#","Asset ontology");
  var turtle=adapter.exportTurtle(item);assertTrue(turtle.contains("owl:Ontology"));assertTrue(turtle.contains("Asset"));
 }

 @Test void importsTurtleIntoUom(){
  var ontology=new OntologyDefinition(UUID.randomUUID(),"Asset","https://example.org/asset#","Asset ontology");
  String turtle="""
   @prefix owl: <http://www.w3.org/2002/07/owl#> .
   @prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .
   @prefix xsd: <http://www.w3.org/2001/XMLSchema#> .
   <https://example.org/asset#Asset> a owl:Class ; rdfs:label "Asset" .
   <https://example.org/asset#Site> a owl:Class ; rdfs:label "Site" .
   <https://example.org/asset#assetCode> a owl:DatatypeProperty ; rdfs:domain <https://example.org/asset#Asset> ; rdfs:range xsd:string .
   <https://example.org/asset#locatedAt> a owl:ObjectProperty ; rdfs:domain <https://example.org/asset#Asset> ; rdfs:range <https://example.org/asset#Site> .
   """;
  var imported=adapter.importTurtle(ontology,turtle);
  assertTrue(imported.classes().size()==2);assertTrue(imported.properties().size()==2);
  assertTrue(imported.properties().stream().anyMatch(p->p.kind()==PropertyKind.DATATYPE));
  assertTrue(imported.properties().stream().anyMatch(p->p.kind()==PropertyKind.OBJECT));
 }

 @Test void exportsUomClassesAndBothPropertyKinds(){
  var ontology=new OntologyDefinition(UUID.randomUUID(),"Manufacturing","https://example.org/manufacturing#","Manufacturing ontology");
  var asset=new OntologyClass("asset","https://example.org/manufacturing#Asset","Asset","Managed asset",null,
    "A resource owned or managed by the enterprise.",List.of("Equipment","Machine"),"Manufacturing",List.of("Press machine"));
  var site=new OntologyClass("site","https://example.org/manufacturing#Site","Site","",null);
  var code=new OntologyProperty("code","https://example.org/manufacturing#assetCode","asset code","",PropertyKind.DATATYPE,
    asset.uri(),"http://www.w3.org/2001/XMLSchema#string");
  var location=new OntologyProperty("location","https://example.org/manufacturing#locatedAt","located at","",PropertyKind.OBJECT,
    asset.uri(),site.uri(),Set.of(),null,"The site where the asset is installed.",List.of("installed at"),"Physical location",List.of("Plant A"));
  var turtle=adapter.exportTurtle(ontology,new OntologyModel(List.of(asset,site),List.of(code,location)));
  assertTrue(turtle.contains("owl:Class"));assertTrue(turtle.contains("owl:DatatypeProperty"));assertTrue(turtle.contains("owl:ObjectProperty"));
  assertTrue(turtle.contains("assetCode"));assertTrue(turtle.contains("locatedAt"));assertTrue(turtle.contains("skos:definition"));
  var imported=adapter.importTurtle(ontology,turtle);
  var importedAsset=imported.classes().stream().filter(c->c.uri().equals(asset.uri())).findFirst().orElseThrow();
  assertTrue(importedAsset.definition().equals(asset.definition()));
  assertTrue(importedAsset.synonyms().contains("Equipment"));
  var importedLocation=imported.properties().stream().filter(p->p.uri().equals(location.uri())).findFirst().orElseThrow();
  assertTrue(importedLocation.definition().equals(location.definition()));
  assertTrue(importedLocation.examples().contains("Plant A"));
 }

 @Test void exportsAndImportsObjectPropertyCharacteristicsAndInverse() {
  var ontology=new OntologyDefinition(UUID.randomUUID(),"Manufacturing","https://example.org/manufacturing#","Manufacturing ontology");
  var asset=new OntologyClass("asset","https://example.org/manufacturing#Asset","Asset","",null);
  var site=new OntologyClass("site","https://example.org/manufacturing#Site","Site","",null);
  var locatedAt=new OntologyProperty("locatedAt","https://example.org/manufacturing#locatedAt","located at","",PropertyKind.OBJECT,
    asset.uri(),site.uri(),Set.of(PropertyCharacteristic.FUNCTIONAL),"https://example.org/manufacturing#containsAsset");
  var containsAsset=new OntologyProperty("containsAsset","https://example.org/manufacturing#containsAsset","contains asset","",PropertyKind.OBJECT,
    site.uri(),asset.uri(),Set.of(PropertyCharacteristic.INVERSE_FUNCTIONAL),"https://example.org/manufacturing#locatedAt");
  var turtle=adapter.exportTurtle(ontology,new OntologyModel(List.of(asset,site),List.of(locatedAt,containsAsset)));
  assertTrue(turtle.contains("FunctionalProperty")); assertTrue(turtle.contains("inverseOf"));
  var imported=adapter.importTurtle(ontology,turtle);
  assertTrue(imported.properties().stream().anyMatch(p -> p.characteristics().contains(PropertyCharacteristic.FUNCTIONAL)));
  assertTrue(imported.properties().stream().anyMatch(p -> "https://example.org/manufacturing#containsAsset".equals(p.inverseOfUri())));
 }
}
