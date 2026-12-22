package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.PropertyKind;
import io.ostudio.ontology.semantic.SemanticQueryModels.PropertyQuery;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.stereotype.Service;
@Service
public class PropertyQueryService {
 private final SemanticModelProvider modelProvider;
 public PropertyQueryService(SemanticModelProvider modelProvider){this.modelProvider=modelProvider;}
 public PropertyQuery query(UUID ontologyId,UUID versionId,String conceptUri){
  if(conceptUri==null||conceptUri.isBlank())throw new IllegalArgumentException("Concept URI is required");
  var model=modelProvider.load(ontologyId,versionId).model();
  if(model.classes().stream().noneMatch(c->c.uri().equals(conceptUri)))throw new IllegalArgumentException("Unknown concept URI: "+conceptUri);
  var outgoing=model.properties().stream().filter(p->p.domainUri().equals(conceptUri)).sorted(Comparator.comparing(p->p.label().toLowerCase(java.util.Locale.ROOT))).toList();
  var incoming=model.properties().stream().filter(p->p.kind()==PropertyKind.OBJECT&&p.rangeUri().equals(conceptUri)).sorted(Comparator.comparing(p->p.label().toLowerCase(java.util.Locale.ROOT))).toList();
  return new PropertyQuery(conceptUri,outgoing,incoming);
 }
}
