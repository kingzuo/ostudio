package io.ostudio.ontology.api;
import io.ostudio.ontology.application.OntologyService;
import io.ostudio.ontology.domain.OntologyDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/ontologies")
public class OntologyController {
 private final OntologyService service;
 public OntologyController(OntologyService service) { this.service=service; }
 public record CreateOntologyRequest(@NotBlank String name,@NotBlank String namespace,String description) {}
 @GetMapping public List<OntologyDefinition> list() { return service.list(); }
 @PostMapping public OntologyDefinition create(@Valid @RequestBody CreateOntologyRequest req) { return service.create(req.name(),req.namespace(),req.description()); }
 @GetMapping("/{id}") public OntologyDefinition get(@PathVariable UUID id) { return service.get(id); }
 @GetMapping(value="/{id}/export",produces="text/turtle") public String export(@PathVariable UUID id) { return service.exportTurtle(id); }
}
