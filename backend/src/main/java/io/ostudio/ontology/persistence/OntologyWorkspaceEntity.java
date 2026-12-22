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
 @Column(name="workflow_status",nullable=false,length=24) private String workflowStatus="DRAFT";
 @Column(name="review_comment",columnDefinition="text") private String reviewComment;
 @Column(name="submitted_at") private Instant submittedAt;
 @Column(name="reviewed_at") private Instant reviewedAt;
 @Version @Column(nullable=false) private Long version;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected OntologyWorkspaceEntity() {}
 public OntologyWorkspaceEntity(UUID id,String name,String namespace,String description,String modelJson){this.id=id;this.name=name;this.namespace=namespace;this.description=description;this.modelJson=modelJson;}
 @PrePersist void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
 @PreUpdate void onUpdate(){updatedAt=Instant.now();}
 public UUID getId(){return id;} public String getName(){return name;} public String getNamespace(){return namespace;} public String getDescription(){return description;} public String getModelJson(){return modelJson;} public Long getVersion(){return version;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
 public String getWorkflowStatus(){return workflowStatus;} public String getReviewComment(){return reviewComment;} public Instant getSubmittedAt(){return submittedAt;} public Instant getReviewedAt(){return reviewedAt;}
 public void updateMetadata(String name,String namespace,String description){this.name=name;this.namespace=namespace;this.description=description;}
 public void updateModelJson(String modelJson){if(!this.modelJson.equals(modelJson)){this.modelJson=modelJson;if(!"DRAFT".equals(workflowStatus)){workflowStatus="DRAFT";reviewComment=null;submittedAt=null;reviewedAt=null;}}}
 public void submitForReview(){if(!"DRAFT".equals(workflowStatus)&&!"REJECTED".equals(workflowStatus))throw new IllegalStateException("Only a draft or rejected ontology can be submitted for review");workflowStatus="IN_REVIEW";reviewComment=null;submittedAt=Instant.now();reviewedAt=null;}
 public void review(boolean approved,String comment){if(!"IN_REVIEW".equals(workflowStatus))throw new IllegalStateException("Only an ontology under review can be reviewed");workflowStatus=approved?"APPROVED":"REJECTED";reviewComment=comment;reviewedAt=Instant.now();}
 public void markPublished(){if(!"APPROVED".equals(workflowStatus))throw new IllegalStateException("Only an approved ontology can be published");workflowStatus="DRAFT";reviewComment=null;submittedAt=null;reviewedAt=null;}
}
