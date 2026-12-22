package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.OntologyClass;
import io.ostudio.ontology.domain.OntologyModel;
import io.ostudio.ontology.semantic.SemanticQueryModels.ConceptSearchHit;
import java.util.*;
import org.springframework.stereotype.Service;
@Service
public class ConceptSearchService {
 private final SemanticModelProvider modelProvider;
 public ConceptSearchService(SemanticModelProvider modelProvider){this.modelProvider=modelProvider;}
 public List<ConceptSearchHit> search(UUID ontologyId,UUID versionId,String query,int requestedLimit){return search(modelProvider.load(ontologyId,versionId).model(),query,requestedLimit);}
 public List<ConceptSearchHit> search(OntologyModel model,String query,int requestedLimit){
  if(query==null||query.isBlank())throw new IllegalArgumentException("Search query is required");
  String term=query.trim().toLowerCase(Locale.ROOT);int limit=Math.max(1,Math.min(requestedLimit,50));List<ConceptSearchHit> hits=new ArrayList<>();
  for(OntologyClass c:model.classes()){
   int score=0;List<String> matched=new ArrayList<>();
   if(contains(c.label(),term)){score=Math.max(score,c.label().equalsIgnoreCase(query.trim())?100:80);matched.add("label");}
   if(c.synonyms().stream().anyMatch(v->contains(v,term))){score=Math.max(score,75);matched.add("synonyms");}
   if(contains(c.definition(),term)){score=Math.max(score,50);matched.add("definition");}
   if(contains(c.scope(),term)){score=Math.max(score,30);matched.add("scope");}
   if(c.examples().stream().anyMatch(v->contains(v,term))){score=Math.max(score,20);matched.add("examples");}
   if(contains(c.comment(),term)){score=Math.max(score,10);matched.add("comment");}
   if(score>0)hits.add(new ConceptSearchHit(c,score,matched));
  }
  return hits.stream().sorted(Comparator.comparingInt(ConceptSearchHit::score).reversed().thenComparing(h->h.concept().label(),String.CASE_INSENSITIVE_ORDER).thenComparing(h->h.concept().uri())).limit(limit).toList();
 }
 private static boolean contains(String value,String term){return value!=null&&value.toLowerCase(Locale.ROOT).contains(term);}
}
