package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.OntologyClass;
import io.ostudio.ontology.semantic.SemanticQueryModels.ConceptDetail;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.stereotype.Service;
@Service
public class ConceptDetailService {
 private final SemanticModelProvider modelProvider;
 public ConceptDetailService(SemanticModelProvider modelProvider){this.modelProvider=modelProvider;}
 public ConceptDetail get(UUID ontologyId,UUID versionId,String conceptUri){
  if(conceptUri==null||conceptUri.isBlank())throw new IllegalArgumentException("Concept URI is required");
  var model=modelProvider.load(ontologyId,versionId).model();
  OntologyClass concept=model.classes().stream().filter(c->c.uri().equals(conceptUri)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown concept URI: "+conceptUri));
  OntologyClass parent=concept.superClassUri()==null?null:model.classes().stream().filter(c->c.uri().equals(concept.superClassUri())).findFirst().orElse(null);
  var children=model.classes().stream().filter(c->conceptUri.equals(c.superClassUri())).sorted(Comparator.comparing(OntologyClass::label,String.CASE_INSENSITIVE_ORDER)).toList();
  var properties=model.properties().stream().filter(p->p.domainUri().equals(conceptUri)||p.rangeUri().equals(conceptUri)).sorted(Comparator.comparing(p->p.label().toLowerCase(java.util.Locale.ROOT))).toList();
  var constraints=model.constraints().stream().filter(c->c.targetClassUri().equals(conceptUri)).toList();
  return new ConceptDetail(concept,parent,children,properties,constraints);
 }
}
