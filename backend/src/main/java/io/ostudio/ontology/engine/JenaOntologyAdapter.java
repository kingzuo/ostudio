package io.ostudio.ontology.engine;

import io.ostudio.ontology.domain.*;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.springframework.stereotype.Component;

@Component
public class JenaOntologyAdapter implements OntologyEnginePort {
 @Override public String exportTurtle(OntologyDefinition ontology){return exportTurtle(ontology,OntologyModel.empty());}
 @Override public String exportTurtle(OntologyDefinition ontology,OntologyModel uom){
  Model model=ModelFactory.createDefaultModel();
  try {
   model.setNsPrefix("owl",OWL.NS); model.setNsPrefix("rdf",RDF.uri); model.setNsPrefix("rdfs",RDFS.uri); model.setNsPrefix("base",ontology.namespace());
   var root=model.createResource(ontology.namespace()); root.addProperty(RDF.type,OWL.Ontology); root.addProperty(RDFS.label,ontology.name());
   if(ontology.description()!=null&&!ontology.description().isBlank()) root.addProperty(RDFS.comment,ontology.description());
   for(OntologyClass c:uom.classes()){var r=model.createResource(c.uri());r.addProperty(RDF.type,OWL.Class);r.addProperty(RDFS.label,c.label());if(!c.comment().isBlank())r.addProperty(RDFS.comment,c.comment());if(c.superClassUri()!=null)r.addProperty(RDFS.subClassOf,model.createResource(c.superClassUri()));}
   for(OntologyProperty p:uom.properties()){var r=model.createResource(p.uri());r.addProperty(RDF.type,p.kind()==PropertyKind.OBJECT?OWL.ObjectProperty:OWL.DatatypeProperty);r.addProperty(RDFS.label,p.label());if(!p.comment().isBlank())r.addProperty(RDFS.comment,p.comment());r.addProperty(RDFS.domain,model.createResource(p.domainUri()));r.addProperty(RDFS.range,model.createResource(p.rangeUri()));}
   var out=new java.io.StringWriter();model.write(out,"TURTLE");return out.toString();
  } finally {model.close();}
 }
}
