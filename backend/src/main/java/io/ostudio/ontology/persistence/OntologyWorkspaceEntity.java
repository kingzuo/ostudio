package io.ostudio.ontology.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ontology_workspace")
public class OntologyWorkspaceEntity {
 @Id private UUID id;
 @Column(nullable=false,length=240) private String name;
 @Column(nullable=false,columnDefinition="text") private String namespace;
 @Column(columnDefinition="text") private String description;
 @Column(name="model_json",nullable=false,columnDefinition="text") private String modelJson;
 @Version @Column(nullable=false) private Long version;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected OntologyWorkspaceEntity() {}
 public OntologyWorkspaceEntity(UUID id,String name,String namespace,String description,String modelJson){this.id=id;this.name=name;this.namespace=namespace;this.description=description;this.modelJson=modelJson;}
 @PrePersist void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
 @PreUpdate void onUpdate(){updatedAt=Instant.now();}
 public UUID getId(){return id;} public String getName(){return name;} public String getNamespace(){return namespace;} public String getDescription(){return description;} public String getModelJson(){return modelJson;} public Long getVersion(){return version;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
 public void updateMetadata(String name,String namespace,String description){this.name=name;this.namespace=namespace;this.description=description;}
 public void updateModelJson(String modelJson){this.modelJson=modelJson;}
}
