package io.ostudio.ontology.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.ontology.domain.*;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.persistence.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class OntologyVersionServiceTest {
 private final OntologyWorkspaceRepository workspaces=mock(OntologyWorkspaceRepository.class);
 private final OntologyVersionRepository versions=mock(OntologyVersionRepository.class);
 private final OntologyEnginePort engine=mock(OntologyEnginePort.class);
 private final OntologyService ontologyService=mock(OntologyService.class);
 private final AuditService audit=mock(AuditService.class);
 private final OntologyDependencyService dependencies=mock(OntologyDependencyService.class);
 private final OntologyVersionService service=new OntologyVersionService(workspaces,versions,new ObjectMapper(),engine,ontologyService,audit,dependencies);

 @Test void publishesImmutableSnapshotWithNextVersionNumber(){
  UUID id=UUID.randomUUID();var workspace=new OntologyWorkspaceEntity(id,"Asset","https://example.org/asset#",null,"{\"classes\":[],\"properties\":[]}");
  workspace.submitForReview();workspace.review(true,"Approved for release");
  when(workspaces.findByIdForUpdate(id)).thenReturn(Optional.of(workspace));
  when(versions.findTopByOntologyIdOrderByVersionNumberDesc(id)).thenReturn(Optional.empty());
  when(dependencies.resolveLockManifest(id)).thenReturn("[]");
  when(engine.exportTurtle(any(OntologyDefinition.class),any(OntologyModel.class))).thenReturn("@prefix ex: <https://example.org/> . ex:Asset a ex:Concept .");
  when(versions.saveAndFlush(any())).thenAnswer(invocation->invocation.getArgument(0));
  var published=service.publish(id,"Initial release");
  assertEquals(1,published.version().versionNumber());assertEquals("Initial release",published.version().label());
  var captor=org.mockito.ArgumentCaptor.forClass(OntologyVersionEntity.class);verify(versions).saveAndFlush(captor.capture());
  assertTrue(captor.getValue().getSnapshotJson().contains("classes"));assertTrue(captor.getValue().getTurtle().contains("Asset"));
  assertEquals("DRAFT",workspace.getWorkflowStatus());
 }

 @Test void comparesAddedRemovedAndModifiedItemsByUri(){
  UUID ontologyId=UUID.randomUUID(),fromId=UUID.randomUUID(),toId=UUID.randomUUID();
  var from=new OntologyVersionEntity(fromId,ontologyId,1,"v1","{\"classes\":[{\"id\":\"1\",\"uri\":\"urn:a\",\"label\":\"A\",\"comment\":\"\",\"superClassUri\":null}],\"properties\":[]}", "old");
  var to=new OntologyVersionEntity(toId,ontologyId,2,"v2","{\"classes\":[{\"id\":\"1\",\"uri\":\"urn:a\",\"label\":\"A2\",\"comment\":\"\",\"superClassUri\":null},{\"id\":\"2\",\"uri\":\"urn:b\",\"label\":\"B\",\"comment\":\"\",\"superClassUri\":null}],\"properties\":[]}", "new");
  when(workspaces.existsById(ontologyId)).thenReturn(true);
  when(versions.findByIdAndOntologyId(fromId,ontologyId)).thenReturn(Optional.of(from));
  when(versions.findByIdAndOntologyId(toId,ontologyId)).thenReturn(Optional.of(to));
  var result=service.compare(ontologyId,fromId,toId);
  assertEquals(2,result.classChanges().size());
  assertEquals(OntologyVersionComparison.ChangeType.MODIFIED,result.classChanges().get(0).type());
  assertEquals(OntologyVersionComparison.ChangeType.ADDED,result.classChanges().get(1).type());
 }

 @Test void detectsPropertyCharacteristicAndInverseChanges(){
  UUID ontologyId=UUID.randomUUID(),fromId=UUID.randomUUID(),toId=UUID.randomUUID();
  String ns="https://example.org/asset#";
  var oldModel=new OntologyModel(List.of(new OntologyClass("asset",ns+"Asset","Asset","",null),
      new OntologyClass("site",ns+"Site","Site","",null)),
      List.of(new OntologyProperty("locatedAt",ns+"locatedAt","located at","",PropertyKind.OBJECT,ns+"Asset",ns+"Site"),
          new OntologyProperty("containsAsset",ns+"containsAsset","contains asset","",PropertyKind.OBJECT,ns+"Site",ns+"Asset")));
  var newModel=new OntologyModel(List.of(new OntologyClass("asset",ns+"Asset","Asset","",null),
      new OntologyClass("site",ns+"Site","Site","",null)),
      List.of(new OntologyProperty("locatedAt",ns+"locatedAt","located at","",PropertyKind.OBJECT,ns+"Asset",ns+"Site",
          Set.of(PropertyCharacteristic.FUNCTIONAL),ns+"containsAsset"),
          new OntologyProperty("containsAsset",ns+"containsAsset","contains asset","",PropertyKind.OBJECT,ns+"Site",ns+"Asset",
              Set.of(),ns+"locatedAt")));
  var mapper=new ObjectMapper();
  try {
   var from=new OntologyVersionEntity(fromId,ontologyId,1,"v1",mapper.writeValueAsString(oldModel),"old");
   var to=new OntologyVersionEntity(toId,ontologyId,2,"v2",mapper.writeValueAsString(newModel),"new");
   when(workspaces.existsById(ontologyId)).thenReturn(true);
   when(versions.findByIdAndOntologyId(fromId,ontologyId)).thenReturn(Optional.of(from));
   when(versions.findByIdAndOntologyId(toId,ontologyId)).thenReturn(Optional.of(to));
   var result=service.compare(ontologyId,fromId,toId);
   assertEquals(2,result.propertyChanges().size());
   assertTrue(result.propertyChanges().stream().allMatch(change ->
       change.type() == OntologyVersionComparison.ChangeType.MODIFIED));
  } catch (Exception e) { throw new AssertionError(e); }
 }

 @Test void restoresSnapshotIntoDraftWithoutMutatingPublishedVersion(){
  UUID ontologyId=UUID.randomUUID(),versionId=UUID.randomUUID();
  var snapshot=new OntologyVersionEntity(versionId,ontologyId,1,"v1","{\"classes\":[],\"properties\":[]}", "frozen");
  when(workspaces.findByIdForUpdate(ontologyId)).thenReturn(Optional.of(new OntologyWorkspaceEntity(ontologyId,"Asset","urn:asset:",null,"{}")));
  when(versions.findByIdAndOntologyId(versionId,ontologyId)).thenReturn(Optional.of(snapshot));
  when(ontologyService.replaceModel(ontologyId,OntologyModel.empty())).thenReturn(OntologyModel.empty());
  service.restore(ontologyId,versionId);
  verify(ontologyService).replaceModel(ontologyId,OntologyModel.empty());
  assertEquals("frozen",snapshot.getTurtle());
 }
}
