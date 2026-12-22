package io.ostudio.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ontology_audit_event")
public class OntologyAuditEventEntity {
    @Id private UUID id;
    @Column(name="ontology_id") private UUID ontologyId;
    @Column(nullable=false, length=80) private String actor;
    @Column(name="event_type", nullable=false, length=32) private String eventType;
    @Column(nullable=false, columnDefinition="text") private String details;
    @Column(name="correlation_id", nullable=false) private UUID correlationId;
    @Column(name="occurred_at", nullable=false, updatable=false) private Instant occurredAt;
    protected OntologyAuditEventEntity() {}
    public OntologyAuditEventEntity(UUID ontologyId, String actor, String eventType, String details, UUID correlationId) {
        this.id=UUID.randomUUID(); this.ontologyId=ontologyId; this.actor=actor;
        this.eventType=eventType; this.details=details; this.correlationId=correlationId;
    }
    @PrePersist void onCreate(){occurredAt=Instant.now();}
    public UUID getId(){return id;} public UUID getOntologyId(){return ontologyId;}
    public String getActor(){return actor;} public String getEventType(){return eventType;}
    public String getDetails(){return details;} public UUID getCorrelationId(){return correlationId;}
    public Instant getOccurredAt(){return occurredAt;}
}