package io.ostudio.ontology.engine;

import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.ReadWrite;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.springframework.stereotype.Component;

@Component
public class Tdb2OntologyGraphStore implements OntologyGraphStorePort {
 private final Dataset dataset;
 public Tdb2OntologyGraphStore(Dataset dataset){this.dataset=dataset;}
 private String graphUri(UUID id){return "urn:ostudio:ontology:"+id;}
 @Override public void replaceGraph(UUID ontologyId,String turtle){
  Model incoming=ModelFactory.createDefaultModel();
  Model persistent=ModelFactory.createDefaultModel();
  try {
   RDFDataMgr.read(incoming,new ByteArrayInputStream(turtle.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
   persistent.add(incoming);
   dataset.begin(ReadWrite.WRITE);
   try {dataset.removeNamedModel(graphUri(ontologyId));dataset.addNamedModel(graphUri(ontologyId),persistent);dataset.commit();}
   catch(RuntimeException ex){dataset.abort();throw ex;}
   finally {dataset.end();}
  } finally {incoming.close();}
 }
 @Override public void removeGraph(UUID ontologyId){
  dataset.begin(ReadWrite.WRITE);
  try {dataset.removeNamedModel(graphUri(ontologyId));dataset.commit();}
  catch(RuntimeException ex){dataset.abort();throw ex;}
  finally {dataset.end();}
 }
 @Override public String readGraph(UUID ontologyId){
  dataset.begin(ReadWrite.READ);
  try {
   if(!dataset.containsNamedModel(graphUri(ontologyId)))return null;
   StringWriter out=new StringWriter();RDFDataMgr.write(out,dataset.getNamedModel(graphUri(ontologyId)),Lang.TURTLE);return out.toString();
  } finally {dataset.end();}
 }
}
