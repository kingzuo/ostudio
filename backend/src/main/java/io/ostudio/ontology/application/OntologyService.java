package io.ostudio.ontology.application;

import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service public class OntologyService {
 private final ConcurrentHashMap<UUID,OntologyDefinition> store=new ConcurrentHashMap<>();
 private final ConcurrentHashMap<UUID,OntologyModel> models=new ConcurrentHashMap<>();
 private final OntologyEnginePort engine;\n private final io.ostudio.ontology.engine.OntologyValidationPort validator;
 public OntologyService(OntologyEnginePort engine,io.ostudio.ontology.engine.OntologyValidationPort validator){this.engine=engine;this.validator=validator;}
 public OntologyDefinition create(String name,String namespace,String description){var item=new OntologyDefinition(UUID.randomUUID(),name,namespace,description);store.put(item.id(),item);models.put(item.id(),OntologyModel.empty());return item;}
 public List<OntologyDefinition> list(){return store.values().stream().toList();}
 public OntologyDefinition get(UUID id){var item=store.get(id);if(item==null)throw new OntologyNotFoundException(id);return item;}
 public OntologyModel getModel(UUID id){get(id);return models.getOrDefault(id,OntologyModel.empty());}
 public OntologyModel replaceModel(UUID id,OntologyModel model){get(id);models.put(id,model);return model;}
 public String exportTurtle(UUID id){return engine.exportTurtle(get(id),getModel(id));}
 public OntologyModel importTurtle(UUID id,String turtle){var parsed=engine.importTurtle(get(id),turtle);models.put(id,parsed);return parsed;}\n public io.ostudio.ontology.engine.ShaclValidationResult validate(UUID id,String shapesTurtle,String dataTurtle){get(id);return validator.validate(shapesTurtle,dataTurtle);}
}
