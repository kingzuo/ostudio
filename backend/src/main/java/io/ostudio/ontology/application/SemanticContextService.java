package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.semantic.SemanticQueryModels.ContextRequest;
import io.ostudio.ontology.semantic.SemanticQueryModels.SemanticContext;
import java.util.*;
import org.springframework.stereotype.Service;
@Service
public class SemanticContextService {
 private final OntologyService ontologyService;private final OntologyVersionService versionService;private final ConceptSearchService conceptSearchService;
 public SemanticContextService(OntologyService ontologyService,OntologyVersionService versionService,ConceptSearchService conceptSearchService){this.ontologyService=ontologyService;this.versionService=versionService;this.conceptSearchService=conceptSearchService;}
 public SemanticContext build(UUID ontologyId,ContextRequest request){
  if(request==null)throw new IllegalArgumentException("Semantic context request is required");
  if(request.query().isBlank()&&request.conceptUris().isEmpty())throw new IllegalArgumentException("A query or at least one concept URI is required");
  int maxDepth=request.maxDepth()==null?1:Math.max(0,Math.min(request.maxDepth(),3));
  int maxConcepts=request.maxConcepts()==null?12:Math.max(1,Math.min(request.maxConcepts(),50));
  var definition=ontologyService.get(ontologyId);var model=ontologyService.getModel(ontologyId);
  Set<String> known=model.classes().stream().map(OntologyClass::uri).collect(java.util.stream.Collectors.toSet());
  LinkedHashSet<String> included=new LinkedHashSet<>();
  for(String uri:request.conceptUris()){if(!known.contains(uri))throw new IllegalArgumentException("Unknown concept URI: "+uri);included.add(uri);}
  if(included.isEmpty())conceptSearchService.search(ontologyId,request.query(),Math.min(5,maxConcepts)).forEach(hit->included.add(hit.concept().uri()));
  if(included.isEmpty())throw new IllegalArgumentException("No concepts matched the semantic context query");
  boolean truncated=included.size()>maxConcepts;
  if(truncated){LinkedHashSet<String> limited=new LinkedHashSet<>(included.stream().limit(maxConcepts).toList());included=limited;}
  ArrayDeque<DepthEntry> queue=new ArrayDeque<>();included.forEach(uri->queue.add(new DepthEntry(uri,0)));
  Set<String> expanded=new LinkedHashSet<>();
  while(!queue.isEmpty()){
   DepthEntry current=queue.removeFirst();if(current.depth()>=maxDepth||!expanded.add(current.uri()))continue;
   for(OntologyProperty p:model.properties()){
    if(p.kind()!=PropertyKind.OBJECT)continue;
    String neighbor=p.domainUri().equals(current.uri())?p.rangeUri():p.rangeUri().equals(current.uri())?p.domainUri():null;
    if(neighbor==null||included.contains(neighbor))continue;
    if(included.size()>=maxConcepts){truncated=true;continue;}
    included.add(neighbor);queue.addLast(new DepthEntry(neighbor,current.depth()+1));
   }
  }
  List<OntologyClass> concepts=model.classes().stream().filter(c->included.contains(c.uri())).toList();
  List<OntologyProperty> properties=model.properties().stream().filter(p->included.contains(p.domainUri())||(p.kind()==PropertyKind.OBJECT&&included.contains(p.rangeUri()))).toList();
  Set<String> propertyUris=properties.stream().map(OntologyProperty::uri).collect(java.util.stream.Collectors.toSet());
  var constraints=model.constraints().stream().filter(c->included.contains(c.targetClassUri())&&propertyUris.contains(c.targetPropertyUri())).toList();
  var versions=versionService.list(ontologyId);var latest=versions.isEmpty()?null:versions.get(0);
  return new SemanticContext(ontologyId,definition.name(),definition.namespace(),request.query(),latest,concepts,properties,constraints,truncated);
 }
 private record DepthEntry(String uri,int depth){}
}
