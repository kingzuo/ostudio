package io.ostudio.ontology.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.engine.OntologyGraphStorePort;
import io.ostudio.ontology.engine.OntologyValidationPort;
import io.ostudio.ontology.engine.ShaclValidationResult;
import io.ostudio.ontology.engine.UomConstraintShaclAdapter;
import io.ostudio.ontology.persistence.OntologyDependencyRepository;
import io.ostudio.ontology.persistence.OntologyWorkspaceEntity;
import io.ostudio.ontology.persistence.OntologyWorkspaceRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OntologyService {
 private static final Logger log=LoggerFactory.getLogger(OntologyService.class);
 private final OntologyWorkspaceRepository repository;
 private final OntologyDependencyRepository dependencies;
 private final ObjectMapper objectMapper;
 private final OntologyEnginePort engine;
 private final OntologyValidationPort validator;
 private final UomConstraintShaclAdapter constraintAdapter;
 private final OntologyGraphStorePort graphStore;
 private final AuditService audit;

 public OntologyService(OntologyWorkspaceRepository repository,OntologyDependencyRepository dependencies,ObjectMapper objectMapper,OntologyEnginePort engine,OntologyValidationPort validator,OntologyGraphStorePort graphStore,AuditService audit,UomConstraintShaclAdapter constraintAdapter){
  this.repository=repository;this.dependencies=dependencies;this.objectMapper=objectMapper;this.engine=engine;this.validator=validator;this.graphStore=graphStore;this.audit=audit;this.constraintAdapter=constraintAdapter;
 }
 @Transactional
 public OntologyDefinition create(String name,String namespace,String description){
  var id=UUID.randomUUID();var model=OntologyModel.empty();
  var saved=repository.saveAndFlush(new OntologyWorkspaceEntity(id,name,namespace,description,writeModel(model)));
  syncSemanticGraph(saved,model);audit.record(id,"CREATE","{}");return toDefinition(saved);
 }
 public List<OntologyDefinition> list(){return repository.findAll(Sort.by(Sort.Direction.DESC,"updatedAt")).stream().map(this::toDefinition).toList();}
 public OntologyDefinition get(UUID id){return toDefinition(find(id));}
 @Transactional
 public void delete(UUID id){
  var workspace=find(id);
  if(dependencies.existsByTargetOntologyId(id))throw new IllegalStateException("This ontology is referenced by another ontology and cannot be deleted");
  try{audit.record(id,"DELETE",objectMapper.writeValueAsString(Map.of("ontologyId",id.toString(),"name",workspace.getName())));}
  catch(JsonProcessingException ex){throw new IllegalStateException("Could not serialize ontology deletion audit event",ex);}
  dependencies.deleteAllBySourceOntologyId(id);
  graphStore.removeGraph(id);
  repository.delete(workspace);
 }
 public OntologyModel getModel(UUID id){return readModel(find(id));}
 @Transactional
 public OntologyModel replaceModel(UUID id,OntologyModel model){
  var workspace=find(id);String previous=workspace.getModelJson();workspace.updateModelJson(writeModel(model));var saved=repository.saveAndFlush(workspace);syncSemanticGraph(saved,model);
  if(!previous.equals(saved.getModelJson()))audit.record(id,"UPDATE_DRAFT","{}");return model;
 }
 public String exportTurtle(UUID id){
  var workspace=find(id);var model=readModel(workspace);String turtle=engine.exportTurtle(toDefinition(workspace),model);if(!syncSemanticGraph(workspace,model))return turtle;
  try {String persisted=graphStore.readGraph(id);return persisted==null?turtle:persisted;}catch(RuntimeException ex){log.warn("Could not read TDB2 graph for ontology {}; returning generated RDF",id,ex);return turtle;}
 }
 @Transactional
 public OntologyModel importTurtle(UUID id,String turtle){
  var workspace=find(id);
  var imported=engine.importTurtle(toDefinition(workspace),turtle);
  var existing=readModel(workspace);
  var validConstraints=existing.constraints().stream().filter(constraint ->
      imported.classes().stream().anyMatch(item -> item.uri().equals(constraint.targetClassUri()))
      && imported.properties().stream().anyMatch(item -> item.uri().equals(constraint.targetPropertyUri())
          && item.domainUri().equals(constraint.targetClassUri()))).toList();
  var model=new OntologyModel(imported.classes(),imported.properties(),validConstraints);
  workspace.updateModelJson(writeModel(model));
  var saved=repository.saveAndFlush(workspace);
  syncSemanticGraph(saved,model);
  audit.record(id,"IMPORT","{}");
  return model;
 }
 public ShaclValidationResult validate(UUID id,String shapesTurtle,String dataTurtle){find(id);return validator.validate(shapesTurtle,dataTurtle);}
 public String exportConstraintShapes(UUID id){return constraintAdapter.toShapesTurtle(readModel(find(id)));}
 public ShaclValidationResult validateUomConstraints(UUID id,String dataTurtle){
  OntologyModel model=readModel(find(id));
  return validator.validate(constraintAdapter.toShapesTurtle(model),dataTurtle);
 }

 /** Rebuilds TDB2 projections from the PostgreSQL source of truth after application startup. */
 @EventListener(ApplicationReadyEvent.class)
 public void rebuildSemanticGraphs(){
  for(var workspace:repository.findAll()){
   try {syncSemanticGraph(workspace,readModel(workspace));}
   catch(RuntimeException ex){log.error("Failed to rebuild TDB2 graph for ontology {}",workspace.getId(),ex);}
  }
 }
 private OntologyWorkspaceEntity find(UUID id){return repository.findById(id).orElseThrow(()->new OntologyNotFoundException(id));}
 private OntologyDefinition toDefinition(OntologyWorkspaceEntity entity){return new OntologyDefinition(entity.getId(),entity.getName(),entity.getNamespace(),entity.getDescription());}
 private OntologyModel readModel(OntologyWorkspaceEntity entity){
  try{return objectMapper.readValue(entity.getModelJson(),OntologyModel.class);}
  catch(JsonProcessingException ex){throw new IllegalStateException("Stored UOM JSON is invalid for ontology "+entity.getId(),ex);}
 }
 private String writeModel(OntologyModel model){
  try{return objectMapper.writeValueAsString(model);}
  catch(JsonProcessingException ex){throw new IllegalStateException("Could not serialize UOM model",ex);}
 }
 private boolean syncSemanticGraph(OntologyWorkspaceEntity workspace,OntologyModel model){
  try{graphStore.replaceGraph(workspace.getId(),engine.exportTurtle(toDefinition(workspace),model));return true;}
  catch(RuntimeException ex){log.error("PostgreSQL draft saved, but TDB2 projection sync failed for ontology {}. It will be retried on startup/export.",workspace.getId(),ex);return false;}
 }
}