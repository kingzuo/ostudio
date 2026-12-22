package io.ostudio.ontology.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.ontology.domain.*;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.engine.*;
import io.ostudio.ontology.persistence.*;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OntologyServiceTest {
 private final OntologyWorkspaceRepository repository=mock(OntologyWorkspaceRepository.class);
 private final OntologyDependencyRepository dependencies=mock(OntologyDependencyRepository.class);
 private final OntologyEnginePort engine=mock(OntologyEnginePort.class);
 private final OntologyValidationPort validator=mock(OntologyValidationPort.class);
 private final OntologyGraphStorePort graphStore=mock(OntologyGraphStorePort.class);
 private final AuditService audit=mock(AuditService.class);
 private final OntologyService service=new OntologyService(repository,dependencies,new ObjectMapper(),engine,validator,graphStore,audit,new UomConstraintShaclAdapter());
 @Test void createsWorkspaceWithPersistedEmptyUom(){
  when(repository.saveAndFlush(any())).thenAnswer(invocation->invocation.getArgument(0));
  when(engine.exportTurtle(any(OntologyDefinition.class),any(OntologyModel.class))).thenReturn("@prefix ex: <https://example.org/> . ex:Asset a ex:Concept .");
  var created=service.create("Asset","https://example.org/asset#","Asset ontology");
  var captor=ArgumentCaptor.forClass(OntologyWorkspaceEntity.class);verify(repository).saveAndFlush(captor.capture());
  assertEquals(created.id(),captor.getValue().getId());assertTrue(captor.getValue().getModelJson().contains("classes"));
  verify(graphStore).replaceGraph(eq(created.id()),anyString());
 }
 @Test void deletesWorkspaceAndItsOwnedResources(){
  UUID id=UUID.randomUUID();var workspace=new OntologyWorkspaceEntity(id,"Asset","https://example.org/asset#",null,"{\"classes\":[],\"properties\":[]}");
  when(repository.findById(id)).thenReturn(Optional.of(workspace));when(dependencies.existsByTargetOntologyId(id)).thenReturn(false);
  service.delete(id);
  var details=org.mockito.ArgumentCaptor.forClass(String.class);verify(audit).record(eq(id),eq("DELETE"),details.capture());assertTrue(details.getValue().contains(id.toString()));assertTrue(details.getValue().contains("Asset"));verify(dependencies).deleteAllBySourceOntologyId(id);verify(graphStore).removeGraph(id);verify(repository).delete(workspace);
 }
 @Test void refusesToDeleteOntologyReferencedByAnotherWorkspace(){
  UUID id=UUID.randomUUID();var workspace=new OntologyWorkspaceEntity(id,"Asset","https://example.org/asset#",null,"{\"classes\":[],\"properties\":[]}");
  when(repository.findById(id)).thenReturn(Optional.of(workspace));when(dependencies.existsByTargetOntologyId(id)).thenReturn(true);
  assertThrows(IllegalStateException.class,()->service.delete(id));verify(repository,never()).delete(any());verify(graphStore,never()).removeGraph(id);
 }
 @Test void readsUomFromPostgresWorkspace(){
  UUID id=UUID.randomUUID();var workspace=new OntologyWorkspaceEntity(id,"Asset","https://example.org/asset#",null,"{\"classes\":[],\"properties\":[]}");
  when(repository.findById(id)).thenReturn(Optional.of(workspace));
  assertTrue(service.getModel(id).classes().isEmpty());
 }
}
