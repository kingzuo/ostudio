package io.ostudio.ontology.persistence;

import io.ostudio.ontology.domain.OntologyDependencyType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ontology_dependency",
    uniqueConstraints = @UniqueConstraint(name = "uk_ontology_dependency_pair",
        columnNames = {"source_ontology_id", "target_ontology_id"}))
public class OntologyDependencyEntity {
    @Id private UUID id;
    @Column(name = "source_ontology_id", nullable = false) private UUID sourceOntologyId;
    @Column(name = "target_ontology_id", nullable = false) private UUID targetOntologyId;
    @Enumerated(EnumType.STRING)
    @Column(name = "dependency_type", nullable = false, length = 16)
    private OntologyDependencyType dependencyType;
    @Column(name = "locked_version_id") private UUID lockedVersionId;
    @Column(name = "namespace_prefix", length = 80) private String namespacePrefix;
    @Column(name = "created_by", nullable = false, length = 80) private String createdBy;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected OntologyDependencyEntity() {}

    public OntologyDependencyEntity(UUID id, UUID sourceOntologyId, UUID targetOntologyId,
            OntologyDependencyType dependencyType, UUID lockedVersionId,
            String namespacePrefix, String createdBy) {
        this.id = id;
        this.sourceOntologyId = sourceOntologyId;
        this.targetOntologyId = targetOntologyId;
        this.dependencyType = dependencyType;
        this.lockedVersionId = lockedVersionId;
        this.namespacePrefix = namespacePrefix;
        this.createdBy = createdBy;
    }

    @PrePersist void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getSourceOntologyId() { return sourceOntologyId; }
    public UUID getTargetOntologyId() { return targetOntologyId; }
    public OntologyDependencyType getDependencyType() { return dependencyType; }
    public UUID getLockedVersionId() { return lockedVersionId; }
    public String getNamespacePrefix() { return namespacePrefix; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(OntologyDependencyType type, UUID versionId, String prefix) {
        this.dependencyType = type;
        this.lockedVersionId = versionId;
        this.namespacePrefix = prefix;
    }
}
