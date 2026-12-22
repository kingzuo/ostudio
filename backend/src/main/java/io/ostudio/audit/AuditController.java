package io.ostudio.audit;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/audit-events")
public class AuditController {
    private final AuditService audit;
    public AuditController(AuditService audit){this.audit=audit;}
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MODELER','REVIEWER','VIEWER')")
    public List<OntologyAuditEventEntity> list(@PathVariable UUID ontologyId){return audit.list(ontologyId);}
}