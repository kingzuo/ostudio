package io.ostudio.ontology.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.persistence.*;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OntologyVersionServiceTest {
 private final OntologyWorkspaceRepository workspaces=mock(OntologyWorkspaceRepository.class);
 private final OntologyVersionRepository versions=mock(OntologyVersionRepository.class);
 private final OntologyEnginePort engine=mock(OntologyEnginePort.class);
 private final OntologyVersionService service=new OntologyVersionService(workspaces,versions,new ObjectMapper(),engine);
 @Test void publishesImmutableSnapshotWithNextVersionNumber(){
  UUID id=UUID.randomUUID();var workspace=new OntologyWorkspaceEntity(id,"Asset","https://example.org/asset#",null,"{\"classes\":[],\"properties\":[]}");
  when(workspaces.findByIdForUpdate(id)).thenReturn(Optional.of(workspace));
  when(versions.findTopByOntologyIdOrderByVersionNumberDesc(id)).thenReturn(Optional.empty());
  when(engine.exportTurtle(any(OntologyDefinition.class),any(OntologyModel.class))).thenReturn("@prefix ex: <https://example.org/> . ex:Asset a ex:Concept .");
  when(versions.saveAndFlush(any())).thenAnswer(invocation->invocation.getArgument(0));
  var published=service.publish(id,"Initial release");
  assertEquals(1,published.version().versionNumber());assertEquals("Initial release",published.version().label());
  var captor=org.mockito.ArgumentCaptor.forClass(OntologyVersionEntity.class);verify(versions).saveAndFlush(captor.capture());
  assertTrue(captor.getValue().getSnapshotJson().contains("classes"));assertTrue(captor.getValue().getTurtle().contains("Asset"));
 }
}
