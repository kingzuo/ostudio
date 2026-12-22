package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.OntologyConstraint;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
@Service
public class ConstraintQueryService {
 private final OntologyService ontologyService;
 public ConstraintQueryService(OntologyService ontologyService){this.ontologyService=ontologyService;}
 public List<OntologyConstraint> query(UUID ontologyId,String conceptUri,String propertyUri){
  if((conceptUri==null||conceptUri.isBlank())&&(propertyUri==null||propertyUri.isBlank()))throw new IllegalArgumentException("Concept URI or property URI is required");
  var model=ontologyService.getModel(ontologyId);
  if(conceptUri!=null&&!conceptUri.isBlank()&&model.classes().stream().noneMatch(c->c.uri().equals(conceptUri)))throw new IllegalArgumentException("Unknown concept URI: "+conceptUri);
  if(propertyUri!=null&&!propertyUri.isBlank()&&model.properties().stream().noneMatch(p->p.uri().equals(propertyUri)))throw new IllegalArgumentException("Unknown property URI: "+propertyUri);
  return model.constraints().stream().filter(c->conceptUri==null||conceptUri.isBlank()||c.targetClassUri().equals(conceptUri)).filter(c->propertyUri==null||propertyUri.isBlank()||c.targetPropertyUri().equals(propertyUri)).toList();
 }
}
