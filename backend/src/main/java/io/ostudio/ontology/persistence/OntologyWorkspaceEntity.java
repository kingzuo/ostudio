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
 @Column(name="submitted_by",length=80) private String submittedBy;
 @Column(name="reviewed_by",length=80) private String reviewedBy;
 @Version @Column(nullable=false) private Long version;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected OntologyWorkspaceEntity() {}
 public OntologyWorkspaceEntity(UUID id,String name,String namespace,String description,String modelJson){this.id=id;this.name=name;this.namespace=namespace;this.description=description;this.modelJson=modelJson;}
 @PrePersist void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
 @PreUpdate void onUpdate(){updatedAt=Instant.now();}
 public UUID getId(){return id;} public String getName(){return name;} public String getNamespace(){return namespace;} public String getDescription(){return description;} public String getModelJson(){return modelJson;} public Long getVersion(){return version;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
 public String getWorkflowStatus(){return workflowStatus;} public String getReviewComment(){return reviewComment;} public Instant getSubmittedAt(){return submittedAt;} public Instant getReviewedAt(){return reviewedAt;} public String getSubmittedBy(){return submittedBy;} public String getReviewedBy(){return reviewedBy;}
 public void updateMetadata(String name,String namespace,String description){this.name=name;this.namespace=namespace;this.description=description;}
 public void updateModelJson(String modelJson){if(!this.modelJson.equals(modelJson)){this.modelJson=modelJson;if(!"DRAFT".equals(workflowStatus)){workflowStatus="DRAFT";reviewComment=null;submittedAt=null;reviewedAt=null;submittedBy=null;reviewedBy=null;}}}
 public void submitForReview(){submitForReview(null);}
 public void submitForReview(String actor){if(!"DRAFT".equals(workflowStatus)&&!"REJECTED".equals(workflowStatus))throw new IllegalStateException("Only a draft or rejected ontology can be submitted for review");workflowStatus="IN_REVIEW";reviewComment=null;submittedAt=Instant.now();reviewedAt=null;submittedBy=actor;reviewedBy=null;}
 public void review(boolean approved,String comment){review(approved,comment,null);}
 public void review(boolean approved,String comment,String actor){if(!"IN_REVIEW".equals(workflowStatus))throw new IllegalStateException("Only an ontology under review can be reviewed");if(actor!=null&&actor.equals(submittedBy))throw new IllegalStateException("The submitter cannot review their own ontology");workflowStatus=approved?"APPROVED":"REJECTED";reviewComment=comment;reviewedAt=Instant.now();reviewedBy=actor;}
 public void markPublished(){if(!"APPROVED".equals(workflowStatus))throw new IllegalStateException("Only an approved ontology can be published");workflowStatus="DRAFT";reviewComment=null;submittedAt=null;reviewedAt=null;submittedBy=null;reviewedBy=null;}
}