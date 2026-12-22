package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.OntologyModel;
import io.ostudio.ontology.domain.OntologyVersionSummary;
import java.util.UUID;
import org.springframework.stereotype.Service;
/** Resolves semantic queries against immutable published snapshots, never mutable drafts. */
@Service
public class SemanticModelProvider {
 private final OntologyVersionService versionService;
 public SemanticModelProvider(OntologyVersionService versionService){this.versionService=versionService;}
 public Snapshot load(UUID ontologyId,UUID versionId){
  var versions=versionService.list(ontologyId);
  if(versions.isEmpty())throw new SemanticVersionUnavailableException("Ontology has no published version; publish an approved version before querying semantic runtime.");
  OntologyVersionSummary selected;
  if(versionId==null)selected=versions.get(0);
  else selected=versions.stream().filter(v->v.id().equals(versionId)).findFirst().orElseThrow(()->new IllegalArgumentException("Version does not belong to this ontology: "+versionId));
  var snapshot=versionService.get(ontologyId,selected.id());
  return new Snapshot(snapshot.summary(),snapshot.model());
 }
 public record Snapshot(OntologyVersionSummary version,OntologyModel model){}
}
