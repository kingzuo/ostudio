package io.ostudio.ontology.application;
import io.ostudio.ontology.domain.OntologyDefinition;
import io.ostudio.ontology.engine.OntologyEnginePort;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
@Service
public class OntologyService {
 private final ConcurrentHashMap<UUID,OntologyDefinition> store=new ConcurrentHashMap<>(); private final OntologyEnginePort engine;
 public OntologyService(OntologyEnginePort engine) { this.engine=engine; }
 public OntologyDefinition create(String name,String namespace,String description) { var item=new OntologyDefinition(UUID.randomUUID(),name,namespace,description); store.put(item.id(),item); return item; }
 public List<OntologyDefinition> list() { return store.values().stream().toList(); }
 public OntologyDefinition get(UUID id) { var item=store.get(id); if(item==null) throw new OntologyNotFoundException(id); return item; }
 public String exportTurtle(UUID id) { return engine.exportTurtle(get(id)); }
}
