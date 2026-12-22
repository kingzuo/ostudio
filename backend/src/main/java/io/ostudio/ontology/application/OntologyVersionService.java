package io.ostudio.ontology.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.persistence.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OntologyVersionService {
 private final OntologyWorkspaceRepository workspaceRepository;
 private final OntologyVersionRepository versionRepository;
 private final ObjectMapper objectMapper;
 private final OntologyEnginePort engine;
 private final OntologyService ontologyService;
 private final AuditService audit;
 private final OntologyDependencyService dependencyService;
 public OntologyVersionService(OntologyWorkspaceRepository workspaceRepository,OntologyVersionRepository versionRepository,ObjectMapper objectMapper,OntologyEnginePort engine,OntologyService ontologyService,AuditService audit,OntologyDependencyService dependencyService){this.workspaceRepository=workspaceRepository;this.versionRepository=versionRepository;this.objectMapper=objectMapper;this.engine=engine;this.ontologyService=ontologyService;this.audit=audit;this.dependencyService=dependencyService;}
 @Transactional
 public OntologyVersionSnapshot publish(UUID ontologyId,String label){
  var workspace=workspaceRepository.findByIdForUpdate(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  if(!"APPROVED".equals(workspace.getWorkflowStatus()))throw new IllegalStateException("Ontology must be approved before publishing");
  if(label==null||label.isBlank())throw new IllegalArgumentException("Version label is required");
  OntologyModel model=readModel(workspace.getModelJson());
  OntologyDefinition definition=new OntologyDefinition(workspace.getId(),workspace.getName(),workspace.getNamespace(),workspace.getDescription());
  String turtle=engine.exportTurtle(definition,model);
  int nextNumber=versionRepository.findTopByOntologyIdOrderByVersionNumberDesc(ontologyId).map(v->v.getVersionNumber()+1).orElse(1);
  String dependencyManifest=dependencyService.resolveLockManifest(ontologyId);
  var entity=new OntologyVersionEntity(UUID.randomUUID(),ontologyId,nextNumber,label.trim(),writeModel(model),turtle,dependencyManifest);
  var saved=versionRepository.saveAndFlush(entity);
  workspace.markPublished();workspaceRepository.saveAndFlush(workspace);
  audit.record(ontologyId,"PUBLISH","{\"versionNumber\":"+nextNumber+"}");
  return toSnapshot(saved);
 }
 @Transactional(readOnly=true)
 public OntologyWorkflowStatus workflowStatus(UUID ontologyId){
  var w=workspaceRepository.findById(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  return new OntologyWorkflowStatus(w.getId(),w.getWorkflowStatus(),w.getReviewComment(),w.getSubmittedAt(),w.getReviewedAt());
 }
 @Transactional
 public OntologyWorkflowStatus submitForReview(UUID ontologyId){return submitForReview(ontologyId,null);}
 @Transactional
 public OntologyWorkflowStatus submitForReview(UUID ontologyId,String actor){
  var w=workspaceRepository.findByIdForUpdate(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  w.submitForReview(actor);workspaceRepository.saveAndFlush(w);audit.record(ontologyId,"SUBMIT_REVIEW","{}");
  return new OntologyWorkflowStatus(w.getId(),w.getWorkflowStatus(),w.getReviewComment(),w.getSubmittedAt(),w.getReviewedAt());
 }
 @Transactional
 public OntologyWorkflowStatus review(UUID ontologyId,boolean approved,String comment){return review(ontologyId,approved,comment,null);}
 @Transactional
 public OntologyWorkflowStatus review(UUID ontologyId,boolean approved,String comment,String actor){
  if(!approved&&(comment==null||comment.isBlank()))throw new IllegalArgumentException("A rejection comment is required");
  var w=workspaceRepository.findByIdForUpdate(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  if(actor!=null&&actor.equals(w.getSubmittedBy()))throw new IllegalStateException("The submitter cannot review their own ontology");
  w.review(approved,comment,actor);workspaceRepository.saveAndFlush(w);
  audit.record(ontologyId,approved?"APPROVE":"REJECT","{}");
  return new OntologyWorkflowStatus(w.getId(),w.getWorkflowStatus(),w.getReviewComment(),w.getSubmittedAt(),w.getReviewedAt());
 }
 @Transactional(readOnly=true)
 public List<OntologyVersionSummary> list(UUID ontologyId){ensureWorkspace(ontologyId);return versionRepository.findByOntologyIdOrderByVersionNumberDesc(ontologyId).stream().map(this::toSummary).toList();}
 @Transactional(readOnly=true)
 public OntologyVersionSnapshot get(UUID ontologyId,UUID versionId){ensureWorkspace(ontologyId);return toSnapshot(findVersion(ontologyId,versionId));}
 @Transactional(readOnly=true)
 public OntologyVersionComparison compare(UUID ontologyId,UUID fromId,UUID toId){
  ensureWorkspace(ontologyId);var from=findVersion(ontologyId,fromId);var to=findVersion(ontologyId,toId);
  return new OntologyVersionComparison(toSummary(from),toSummary(to),
      compareItems(readModel(from.getSnapshotJson()).classes(),readModel(to.getSnapshotJson()).classes(),OntologyClass::uri,(a,b)->a.uri().equals(b.uri())&&a.label().equals(b.label())&&a.comment().equals(b.comment())&&Objects.equals(a.superClassUri(),b.superClassUri())),
      compareItems(readModel(from.getSnapshotJson()).properties(),readModel(to.getSnapshotJson()).properties(),OntologyProperty::uri,(a,b)->a.uri().equals(b.uri())&&a.label().equals(b.label())&&a.comment().equals(b.comment())&&a.kind()==b.kind()&&a.domainUri().equals(b.domainUri())&&a.rangeUri().equals(b.rangeUri())));
 }
 @Transactional
 public OntologyModel restore(UUID ontologyId,UUID versionId){
  workspaceRepository.findByIdForUpdate(ontologyId).orElseThrow(()->new OntologyNotFoundException(ontologyId));
  OntologyModel snapshot=readModel(findVersion(ontologyId,versionId).getSnapshotJson());
  OntologyModel restored=ontologyService.replaceModel(ontologyId,snapshot);audit.record(ontologyId,"RESTORE","{\"versionId\":\""+versionId+"\"}");return restored;
 }
 @Transactional(readOnly=true)
 public String exportTurtle(UUID ontologyId,UUID versionId){ensureWorkspace(ontologyId);return findVersion(ontologyId,versionId).getTurtle();}
 private OntologyVersionEntity findVersion(UUID ontologyId,UUID versionId){return versionRepository.findByIdAndOntologyId(versionId,ontologyId).orElseThrow(()->new OntologyVersionNotFoundException(versionId));}
 private <T> List<OntologyVersionComparison.Change<T>> compareItems(List<T> before,List<T> after,java.util.function.Function<T,String> identity,java.util.function.BiPredicate<T,T> equivalent){
  Map<String,T> left=new TreeMap<>(),right=new TreeMap<>();before.forEach(item->left.put(identity.apply(item),item));after.forEach(item->right.put(identity.apply(item),item));
  Set<String> keys=new TreeSet<>();keys.addAll(left.keySet());keys.addAll(right.keySet());List<OntologyVersionComparison.Change<T>> changes=new ArrayList<>();
  for(String key:keys){T oldValue=left.get(key),newValue=right.get(key);if(oldValue==null)changes.add(new OntologyVersionComparison.Change<>(OntologyVersionComparison.ChangeType.ADDED,null,newValue));else if(newValue==null)changes.add(new OntologyVersionComparison.Change<>(OntologyVersionComparison.ChangeType.REMOVED,oldValue,null));else if(!equivalent.test(oldValue,newValue))changes.add(new OntologyVersionComparison.Change<>(OntologyVersionComparison.ChangeType.MODIFIED,oldValue,newValue));}
  return List.copyOf(changes);
 }
 private void ensureWorkspace(UUID id){if(!workspaceRepository.existsById(id))throw new OntologyNotFoundException(id);}
 private OntologyVersionSummary toSummary(OntologyVersionEntity e){return new OntologyVersionSummary(e.getId(),e.getOntologyId(),e.getVersionNumber(),e.getLabel(),e.getCreatedAt());}
 private OntologyVersionSnapshot toSnapshot(OntologyVersionEntity e){return new OntologyVersionSnapshot(toSummary(e),readModel(e.getSnapshotJson()),e.getDependencyManifestJson());}
 private OntologyModel readModel(String json){try{return objectMapper.readValue(json,OntologyModel.class);}catch(JsonProcessingException ex){throw new IllegalStateException("Stored ontology version snapshot is invalid",ex);}}
 private String writeModel(OntologyModel model){try{return objectMapper.writeValueAsString(model);}catch(JsonProcessingException ex){throw new IllegalStateException("Could not serialize ontology version snapshot",ex);}}
}