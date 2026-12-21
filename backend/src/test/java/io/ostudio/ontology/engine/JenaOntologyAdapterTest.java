package io.ostudio.ontology.engine;
import static org.junit.jupiter.api.Assertions.assertTrue;
import io.ostudio.ontology.domain.OntologyDefinition;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class JenaOntologyAdapterTest {
 @Test void exportsOntologyAsTurtle() { var item=new OntologyDefinition(UUID.randomUUID(),"Asset","https://example.org/asset#","Asset ontology"); var turtle=new JenaOntologyAdapter().exportTurtle(item); assertTrue(turtle.contains("owl:Ontology")); assertTrue(turtle.contains("Asset")); }
}
