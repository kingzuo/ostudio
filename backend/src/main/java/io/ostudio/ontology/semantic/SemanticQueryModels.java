package io.ostudio.ontology.semantic;
import io.ostudio.ontology.domain.*;
import java.util.List;
import java.util.UUID;
public final class SemanticQueryModels {
 private SemanticQueryModels(){}
 public record ConceptSearchHit(OntologyClass concept,int score,List<String> matchedFields){public ConceptSearchHit{matchedFields=List.copyOf(matchedFields);}}
 public record ConceptDetail(OntologyClass concept,OntologyClass superConcept,List<OntologyClass> subConcepts,List<OntologyProperty> properties,List<OntologyConstraint> constraints){public ConceptDetail{subConcepts=List.copyOf(subConcepts);properties=List.copyOf(properties);constraints=List.copyOf(constraints);}}
 public record PropertyQuery(String conceptUri,List<OntologyProperty> outgoing,List<OntologyProperty> incoming){public PropertyQuery{outgoing=List.copyOf(outgoing);incoming=List.copyOf(incoming);}}
 public record ContextRequest(String query,List<String> conceptUris,Integer maxDepth,Integer maxConcepts,UUID versionId){public ContextRequest{query=query==null?"":query.trim();conceptUris=conceptUris==null?List.of():conceptUris.stream().filter(u->u!=null&&!u.isBlank()).map(String::trim).distinct().toList();}}
 public record SemanticContext(UUID ontologyId,String ontologyName,String namespace,String query,OntologyVersionSummary sourceVersion,List<OntologyClass> concepts,List<OntologyProperty> properties,List<OntologyConstraint> constraints,boolean truncated){public SemanticContext{concepts=List.copyOf(concepts);properties=List.copyOf(properties);constraints=List.copyOf(constraints);}}
}
