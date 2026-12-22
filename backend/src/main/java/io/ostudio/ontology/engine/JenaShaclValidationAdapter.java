package io.ostudio.ontology.engine;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.io.StringWriter;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.Lang;
import org.apache.jena.shacl.ShaclValidator;
import org.springframework.stereotype.Component;

/** Executes SHACL validation independently from OWL ontology export/import. */
@Component
public class JenaShaclValidationAdapter implements OntologyValidationPort {
 @Override public ShaclValidationResult validate(String shapesTurtle,String dataTurtle){
  Model shapes=ModelFactory.createDefaultModel(); Model data=ModelFactory.createDefaultModel();
  try {
   RDFDataMgr.read(shapes,new ByteArrayInputStream(shapesTurtle.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
   RDFDataMgr.read(data,new ByteArrayInputStream(dataTurtle.getBytes(StandardCharsets.UTF_8)),Lang.TURTLE);
   var report=ShaclValidator.get().validate(shapes.getGraph(),data.getGraph());
   StringWriter out=new StringWriter(); RDFDataMgr.write(out,report.getModel(),Lang.TURTLE);
   return new ShaclValidationResult(report.conforms(),out.toString());
  } finally {shapes.close();data.close();}
 }
}
