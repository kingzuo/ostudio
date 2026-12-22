package io.ostudio.audit;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OntologyAuditEventRepository extends JpaRepository<OntologyAuditEventEntity, UUID> {
    List<OntologyAuditEventEntity> findByOntologyIdOrderByOccurredAtDesc(UUID ontologyId);
}