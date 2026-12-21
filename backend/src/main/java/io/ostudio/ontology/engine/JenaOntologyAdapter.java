package io.ostudio.ontology.engine;
import io.ostudio.ontology.domain.OntologyDefinition;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.springframework.stereotype.Component;
@Component
public class JenaOntologyAdapter implements OntologyEnginePort {
 @Override public String exportTurtle(OntologyDefinition ontology) {
  Model model=ModelFactory.createDefaultModel(); model.setNsPrefix("owl",OWL.NS); model.setNsPrefix("rdf",RDF.uri); model.setNsPrefix("rdfs",RDFS.uri); model.setNsPrefix("base",ontology.namespace());
  var resource=model.createResource(ontology.namespace()); resource.addProperty(RDF.type,OWL.Ontology); resource.addProperty(RDFS.label,ontology.name());
  if(ontology.description()!=null&&!ontology.description().isBlank()) resource.addProperty(RDFS.comment,ontology.description());
  var writer=new java.io.StringWriter(); model.write(writer,"TURTLE"); model.close(); return writer.toString();
 }
}
