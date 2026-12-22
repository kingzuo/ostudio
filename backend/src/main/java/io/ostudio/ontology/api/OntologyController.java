package io.ostudio.ontology.api;

import io.ostudio.ontology.application.OntologyService;
import io.ostudio.ontology.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/ontologies")
public class OntologyController {
 private final OntologyService service;
 public OntologyController(OntologyService service){this.service=service;}
 public record CreateOntologyRequest(@NotBlank String name,@NotBlank String namespace,String description){}\n public record ValidateRequest(@NotBlank String shapesTurtle,@NotBlank String dataTurtle){}
 @GetMapping public List<OntologyDefinition> list(){return service.list();}
 @PostMapping public OntologyDefinition create(@Valid @RequestBody CreateOntologyRequest req){return service.create(req.name(),req.namespace(),req.description());}
 @GetMapping("/{id}") public OntologyDefinition get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/{id}/model") public OntologyModel getModel(@PathVariable UUID id){return service.getModel(id);}
 @PutMapping(value="/{id}/model",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyModel replaceModel(@PathVariable UUID id,@RequestBody OntologyModel model){return service.replaceModel(id,model);}
 @GetMapping(value="/{id}/export",produces="text/turtle") public String export(@PathVariable UUID id){return service.exportTurtle(id);}
 @PostMapping(value="/{id}/import",consumes="text/turtle") public OntologyModel importTurtle(@PathVariable UUID id,@RequestBody String turtle){return service.importTurtle(id,turtle);}\n @PostMapping(value="/{id}/validate",consumes=MediaType.APPLICATION_JSON_VALUE) public io.ostudio.ontology.engine.ShaclValidationResult validate(@PathVariable UUID id,@Valid @RequestBody ValidateRequest request){return service.validate(id,request.shapesTurtle(),request.dataTurtle());}
}
