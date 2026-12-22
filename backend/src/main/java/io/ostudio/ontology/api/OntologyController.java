package io.ostudio.ontology.api;

import io.ostudio.ontology.application.OntologyService;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.application.OntologyVersionService;
import io.ostudio.ontology.application.OntologyDependencyService;
import io.ostudio.ontology.application.OntologyReasoningService;
import io.ostudio.ontology.engine.ReasoningResult;
import io.ostudio.ontology.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/ontologies")
public class OntologyController {
 private final OntologyService service;
 private final OntologyVersionService versionService;
 private final OntologyDependencyService dependencyService;
 private final OntologyReasoningService reasoningService;
 private final OntologyEnginePort ontologyEngine;
 public OntologyController(OntologyService service,OntologyVersionService versionService,OntologyDependencyService dependencyService,OntologyReasoningService reasoningService,OntologyEnginePort ontologyEngine){this.service=service;this.versionService=versionService;this.dependencyService=dependencyService;this.reasoningService=reasoningService;this.ontologyEngine=ontologyEngine;}
 public record CreateOntologyRequest(@NotBlank String name,@NotBlank String namespace,String description){}
 public record ValidateRequest(@NotBlank String shapesTurtle,@NotBlank String dataTurtle){}\n public record ValidateUomRequest(@NotBlank String dataTurtle){}
 public record ReasoningRequest(@NotBlank String dataTurtle){}
 public record PublishVersionRequest(@NotBlank String label){}
 public record ReviewRequest(boolean approved,String comment){}
 @GetMapping public List<OntologyDefinition> list(){return service.list();}
 @PostMapping public OntologyDefinition create(@Valid @RequestBody CreateOntologyRequest req){return service.create(req.name(),req.namespace(),req.description());}
 @GetMapping("/{id}") public OntologyDefinition get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/{id}/model") public OntologyModel getModel(@PathVariable UUID id){return service.getModel(id);}
 @PutMapping(value="/{id}/model",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyModel replaceModel(@PathVariable UUID id,@RequestBody OntologyModel model){return service.replaceModel(id,model);}
 @GetMapping(value="/{id}/export",produces="text/turtle") public String export(@PathVariable UUID id){return service.exportTurtle(id);}
 @PostMapping(value="/{id}/reasoning/rdfs",consumes=MediaType.APPLICATION_JSON_VALUE) public ReasoningResult reasonRdfs(@PathVariable UUID id,@Valid @RequestBody ReasoningRequest request){return reasoningService.reasonRdfs(id,request.dataTurtle());}
 @PostMapping(value="/{id}/import",consumes="text/turtle") public OntologyModel importTurtle(@PathVariable UUID id,@RequestBody String turtle){return service.importTurtle(id,turtle);}
 @PostMapping(value="/{id}/validate",consumes=MediaType.APPLICATION_JSON_VALUE) public io.ostudio.ontology.engine.ShaclValidationResult validate(@PathVariable UUID id,@Valid @RequestBody ValidateRequest request){return service.validate(id,request.shapesTurtle(),request.dataTurtle());}\n @PostMapping(value="/{id}/validate-uom",consumes=MediaType.APPLICATION_JSON_VALUE) public io.ostudio.ontology.engine.ShaclValidationResult validateUom(@PathVariable UUID id,@Valid @RequestBody ValidateUomRequest request){return service.validateUomConstraints(id,request.dataTurtle());}
 @GetMapping(value="/{id}/constraints/shapes",produces="text/turtle") public String exportConstraintShapes(@PathVariable UUID id){return service.exportConstraintShapes(id);}
 @GetMapping("/{id}/workflow") public OntologyWorkflowStatus workflow(@PathVariable UUID id){return versionService.workflowStatus(id);}
 @PostMapping("/{id}/workflow/submit") public OntologyWorkflowStatus submit(@PathVariable UUID id,Authentication auth){return versionService.submitForReview(id,auth.getName());}
 @PostMapping(value="/{id}/workflow/review",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyWorkflowStatus review(@PathVariable UUID id,@RequestBody ReviewRequest request,Authentication auth){return versionService.review(id,request.approved(),request.comment(),auth.getName());}
 @PostMapping(value="/{id}/versions",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyVersionSnapshot publishVersion(@PathVariable UUID id,@Valid @RequestBody PublishVersionRequest request){return versionService.publish(id,request.label());}
 @GetMapping("/{id}/versions") public List<OntologyVersionSummary> listVersions(@PathVariable UUID id){return versionService.list(id);}
 @GetMapping("/{id}/versions/compare") public OntologyVersionComparison compareVersions(@PathVariable UUID id,@RequestParam UUID from,@RequestParam UUID to){return versionService.compare(id,from,to);}
 @PostMapping("/{id}/versions/{versionId}/restore") public OntologyModel restoreVersion(@PathVariable UUID id,@PathVariable UUID versionId){return versionService.restore(id,versionId);}
 @GetMapping("/{id}/versions/{versionId}") public OntologyVersionSnapshot getVersion(@PathVariable UUID id,@PathVariable UUID versionId){return versionService.get(id,versionId);}
 @GetMapping(value="/{id}/versions/{versionId}/export",produces="text/turtle") public String exportVersion(@PathVariable UUID id,@PathVariable UUID versionId){return versionService.exportTurtle(id,versionId);}
 @GetMapping("/{id}/dependencies") public List<OntologyDependencyView> dependencies(@PathVariable UUID id){return dependencyService.list(id);}
 @GetMapping("/{id}/dependency-graph") public OntologyDependencyGraph dependencyGraph(@PathVariable UUID id){return dependencyService.graph(id);}
 @GetMapping(value="/{id}/semantic-view",produces="text/turtle") public String semanticView(@PathVariable UUID id){return dependencyService.semanticView(id,ontologyEngine).turtle();}
 @PostMapping(value="/{id}/dependencies",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyDependencyView addDependency(@PathVariable UUID id,@RequestBody OntologyDependencyService.UpsertDependencyRequest request,Authentication auth){return dependencyService.add(id,auth.getName(),request);}
 @PutMapping(value="/{id}/dependencies/{dependencyId}",consumes=MediaType.APPLICATION_JSON_VALUE) public OntologyDependencyView updateDependency(@PathVariable UUID id,@PathVariable UUID dependencyId,@RequestBody OntologyDependencyService.UpsertDependencyRequest request,Authentication auth){return dependencyService.update(id,dependencyId,auth.getName(),request);}
 @DeleteMapping("/{id}/dependencies/{dependencyId}") public Map<String,Boolean> removeDependency(@PathVariable UUID id,@PathVariable UUID dependencyId){dependencyService.remove(id,dependencyId);return Map.of("removed",true);}
}
