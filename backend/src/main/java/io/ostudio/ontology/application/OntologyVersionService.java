package io.ostudio.ontology.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.persistence.*;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OntologyVersionService {
 private final OntologyWorkspaceRepository workspaceRepository;
 private final OntologyVersionRepository versionRepository;
 private final ObjectMapper objectMapper;
 private final OntologyEnginePort engine;
 public OntologyVersionService(OntologyWorkspaceRepository workspaceRepository,OntologyVersionRepository versionRepository,ObjectMapper objectMapper,OntologyEnginePort engine){this.workspaceRepository=workspaceRepository;this.versionRepository=versionRepository;this.objectMapper=objectMapper;this.engine=engine;}
 @Transactional
 public OntologyVersionSnapshot publish(UUID ontologyId,String label){
  var workspace=workspaceRepository.findByIdForUpdate(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  if(label==null||label.isBlank())throw new IllegalArgumentException("Version label is required");
  OntologyModel model=readModel(workspace.getModelJson());
  OntologyDefinition definition=new OntologyDefinition(workspace.getId(),workspace.getName(),workspace.getNamespace(),workspace.getDescription());
  String turtle=engine.exportTurtle(definition,model);
  int nextNumber=versionRepository.findTopByOntologyIdOrderByVersionNumberDesc(ontologyId).map(v->v.getVersionNumber()+1).orElse(1);
  var entity=new OntologyVersionEntity(UUID.randomUUID(),ontologyId,nextNumber,label.trim(),writeModel(model),turtle);
  return toSnapshot(versionRepository.saveAndFlush(entity));
 }
 @Transactional(readOnly=true)
 public List<OntologyVersionSummary> list(UUID ontologyId){
  ensureWorkspace(ontologyId);
  return versionRepository.findByOntologyIdOrderByVersionNumberDesc(ontologyId).stream().map(this::toSummary).toList();
 }
 @Transactional(readOnly=true)
 public OntologyVersionSnapshot get(UUID ontologyId,UUID versionId){
  ensureWorkspace(ontologyId);
  var entity=versionRepository.findByIdAndOntologyId(versionId,ontologyId).orElseThrow(()->new OntologyVersionNotFoundException(versionId));
  return toSnapshot(entity);
 }
 @Transactional(readOnly=true)
 public String exportTurtle(UUID ontologyId,UUID versionId){
  ensureWorkspace(ontologyId);
  return versionRepository.findByIdAndOntologyId(versionId,ontologyId).orElseThrow(()->new OntologyVersionNotFoundException(versionId)).getTurtle();
 }
 private void ensureWorkspace(UUID id){if(!workspaceRepository.existsById(id))throw new OntologyNotFoundException(id);}
 private OntologyVersionSummary toSummary(OntologyVersionEntity e){return new OntologyVersionSummary(e.getId(),e.getOntologyId(),e.getVersionNumber(),e.getLabel(),e.getCreatedAt());}
 private OntologyVersionSnapshot toSnapshot(OntologyVersionEntity e){return new OntologyVersionSnapshot(toSummary(e),readModel(e.getSnapshotJson()));}
 private OntologyModel readModel(String json){try{return objectMapper.readValue(json,OntologyModel.class);}catch(JsonProcessingException ex){throw new IllegalStateException("Stored ontology version snapshot is invalid",ex);}}
 private String writeModel(OntologyModel model){try{return objectMapper.writeValueAsString(model);}catch(JsonProcessingException ex){throw new IllegalStateException("Could not serialize ontology version snapshot",ex);}}
}
