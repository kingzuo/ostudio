package io.ostudio.ontology.application;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.semantic.SemanticQueryModels.ContextRequest;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
class SemanticQueryRuntimeTest {
 private static final UUID ID=UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
 private static final String CUSTOMER="https://example.test/Customer",ORDER="https://example.test/Order",NAME="https://example.test/customerName",PLACES="https://example.test/places";
 private OntologyModel model(){
  var customer=new OntologyClass("customer",CUSTOMER,"Customer","","null".equals("x")?null:null,"A person or organization that buys products.",List.of("buyer"),"Commercial party",List.of());
  var order=new OntologyClass("order",ORDER,"Order","","", "A request to purchase goods.",List.of("purchase"),"",List.of());
  var name=new OntologyProperty("customer-name",NAME,"Customer name","",PropertyKind.DATATYPE,CUSTOMER,"http://www.w3.org/2001/XMLSchema#string",Set.of(),null);
  var places=new OntologyProperty("places",PLACES,"places","",PropertyKind.OBJECT,CUSTOMER,ORDER,Set.of(),null);
  var required=new OntologyConstraint("required-name","https://example.test/constraint/required-name","Customer name required","Every customer has a name.",CUSTOMER,NAME,ConstraintKind.REQUIRED,ConstraintSeverity.VIOLATION,Map.of(),"Name is required.",List.of());
  return new OntologyModel(List.of(customer,order),List.of(name,places),List.of(required));
 }
 @Test void searchesSynonymsAndBuildsBoundedContextFromRelationships(){
  var os=mock(OntologyService.class);var vs=mock(OntologyVersionService.class);
  when(os.get(ID)).thenReturn(new OntologyDefinition(ID,"Sales","https://example.test/","Sales ontology"));
  when(os.getModel(ID)).thenReturn(model());
  when(vs.list(ID)).thenReturn(List.of(new OntologyVersionSummary(UUID.randomUUID(),ID,3,"v1.2",Instant.parse("2026-12-22T00:00:00Z"))));
  var search=new ConceptSearchService(os);var hits=search.search(ID,"buyer",10);
  assertEquals(1,hits.size());assertEquals(CUSTOMER,hits.get(0).concept().uri());assertTrue(hits.get(0).matchedFields().contains("synonyms"));
  var context=new SemanticContextService(os,vs,search).build(ID,new ContextRequest("buyer",List.of(),1,10));
  assertEquals(2,context.concepts().size());assertEquals(2,context.properties().size());assertEquals(1,context.constraints().size());assertEquals(3,context.latestPublishedVersion().versionNumber());assertFalse(context.truncated());
 }
 @Test void rejectsEmptyContextRequest(){
  var os=mock(OntologyService.class);var vs=mock(OntologyVersionService.class);var search=new ConceptSearchService(os);
  assertThrows(IllegalArgumentException.class,()->new SemanticContextService(os,vs,search).build(ID,new ContextRequest("",List.of(),1,10)));
 }
}
