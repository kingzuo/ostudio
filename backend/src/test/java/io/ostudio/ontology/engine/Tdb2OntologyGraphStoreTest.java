package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.UUID;
import org.apache.jena.query.Dataset;
import org.apache.jena.tdb2.TDB2Factory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tdb2OntologyGraphStoreTest {
 @TempDir Path tempDir;
 @Test void persistsNamedGraphInTdb2(){
  Dataset dataset=TDB2Factory.connectDataset(tempDir.resolve("tdb").toString());
  try {
   var store=new Tdb2OntologyGraphStore(dataset);UUID id=UUID.randomUUID();
   store.replaceGraph(id,"@prefix ex: <https://example.org/> . ex:Asset a ex:Concept .");
   String graph=store.readGraph(id);
   assertNotNull(graph);assertTrue(graph.contains("Asset"));assertTrue(graph.contains("Concept"));
  } finally {dataset.close();}
 }
}
