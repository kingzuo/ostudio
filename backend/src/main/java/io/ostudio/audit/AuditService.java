package io.ostudio.audit;

import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final OntologyAuditEventRepository repository;
    public AuditService(OntologyAuditEventRepository repository){this.repository=repository;}
    @Transactional
    public void record(UUID ontologyId, String eventType, String details) {
        Authentication auth=SecurityContextHolder.getContext().getAuthentication();
        String actor=auth==null||!auth.isAuthenticated()||"anonymousUser".equals(auth.getName())?"system":auth.getName();
        repository.save(new OntologyAuditEventEntity(ontologyId,actor,eventType,
            details==null?"{}":details, UUID.randomUUID()));
    }
    @Transactional(readOnly=true)
    public List<OntologyAuditEventEntity> list(UUID ontologyId){return repository.findByOntologyIdOrderByOccurredAtDesc(ontologyId);}
}