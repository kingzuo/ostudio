package io.ostudio.ontology.api;
import io.ostudio.ontology.application.*;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import io.ostudio.ontology.engine.ReasoningResult;
import io.ostudio.ontology.semantic.SemanticQueryModels.*;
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
 private final OntologyService service;private final OntologyVersionService versionService;private final OntologyDependencyService dependencyService;private final OntologyReasoningService reasoningService;private final OntologyEnginePort ontologyEngine;
 private final ConceptSearchService conceptSearchService;private final ConceptDetailService conceptDetailService;private final PropertyQueryService propertyQueryService;private final ConstraintQueryService constraintQueryService;private final SemanticContextService semanticContextService;
 public OntologyController(OntologyService service,OntologyVersionService versionService,OntologyDependencyService dependencyService,OntologyReasoningService reasoningService,OntologyEnginePort ontologyEngine,ConceptSearchService conceptSearchService,ConceptDetailService conceptDetailService,PropertyQueryService propertyQueryService,ConstraintQueryService constraintQueryService,SemanticContextService semanticContextService){
  this.service=service;this.versionService=versionService;this.dependencyService=dependencyService;this.reasoningService=reasoningService;this.ontologyEngine=ontologyEngine;this.conceptSearchService=conceptSearchService;this.conceptDetailService=conceptDetailService;this.propertyQueryService=propertyQueryService;this.constraintQueryService=constraintQueryService;this.semanticContextService=semanticContextService;
 }
 public record CreateOntologyRequest(@NotBlank String name,@NotBlank String namespace,String description){}
 public record ValidateRequest(@NotBlank String shapesTurtle,@NotBlank String dataTurtle){}
 public record ValidateUomRequest(@NotBlank String dataTurtle){}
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
 @PostMapping(value="/{id}/validate",consumes=MediaType.APPLICATION_JSON_VALUE) public io.ostudio.ontology.engine.ShaclValidationResult validate(@PathVariable UUID id,@Valid @RequestBody ValidateRequest request){return service.validate(id,request.shapesTurtle(),request.dataTurtle());}
 @PostMapping(value="/{id}/validate-uom",consumes=MediaType.APPLICATION_JSON_VALUE) public io.ostudio.ontology.engine.ShaclValidationResult validateUom(@PathVariable UUID id,@Valid @RequestBody ValidateUomRequest request){return service.validateUomConstraints(id,request.dataTurtle());}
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
 @DeleteMapping("/{id}") public Map<String,Boolean> delete(@PathVariable UUID id,Authentication auth){if(auth==null||auth.getAuthorities().stream().noneMatch(a->"ROLE_ADMIN".equals(a.getAuthority())))throw new org.springframework.security.access.AccessDeniedException("Administrator role required");service.delete(id);return Map.of("deleted",true);}
 @DeleteMapping("/{id}/dependencies/{dependencyId}") public Map<String,Boolean> removeDependency(@PathVariable UUID id,@PathVariable UUID dependencyId){dependencyService.remove(id,dependencyId);return Map.of("removed",true);}
 @GetMapping("/{id}/semantic/concepts/search") public List<ConceptSearchHit> searchConcepts(@PathVariable UUID id,@RequestParam String q,@RequestParam(defaultValue="10") int limit,@RequestParam(required=false) UUID versionId){return conceptSearchService.search(id,versionId,q,limit);}
 @GetMapping("/{id}/semantic/concepts/detail") public ConceptDetail conceptDetail(@PathVariable UUID id,@RequestParam String uri,@RequestParam(required=false) UUID versionId){return conceptDetailService.get(id,versionId,uri);}
 @GetMapping("/{id}/semantic/concepts/properties") public PropertyQuery conceptProperties(@PathVariable UUID id,@RequestParam String uri,@RequestParam(required=false) UUID versionId){return propertyQueryService.query(id,versionId,uri);}
 @GetMapping("/{id}/semantic/concepts/constraints") public List<OntologyConstraint> conceptConstraints(@PathVariable UUID id,@RequestParam(required=false) String uri,@RequestParam(required=false) String propertyUri,@RequestParam(required=false) UUID versionId){return constraintQueryService.query(id,versionId,uri,propertyUri);}
 @PostMapping(value="/{id}/semantic/context",consumes=MediaType.APPLICATION_JSON_VALUE) public SemanticContext semanticContext(@PathVariable UUID id,@RequestBody ContextRequest request){return semanticContextService.build(id,request);}
}
