package io.ostudio.ontology.application;

import static org.junit.jupiter.api.Assertions.*;
import io.ostudio.ontology.persistence.OntologyWorkspaceEntity;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OntologyWorkflowTest {
 @Test void enforcesDraftReviewApprovalAndRejectionTransitions() {
  var workspace = new OntologyWorkspaceEntity(UUID.randomUUID(),"Asset","urn:asset:",null,"{}");
  assertEquals("DRAFT",workspace.getWorkflowStatus());
  workspace.submitForReview();
  assertEquals("IN_REVIEW",workspace.getWorkflowStatus());
  workspace.review(false,"Missing domain definitions");
  assertEquals("REJECTED",workspace.getWorkflowStatus());
  assertEquals("Missing domain definitions",workspace.getReviewComment());
  workspace.submitForReview();
  workspace.review(true,"Looks good");
  assertEquals("APPROVED",workspace.getWorkflowStatus());
  workspace.markPublished();
  assertEquals("DRAFT",workspace.getWorkflowStatus());
 }
 @Test void editingApprovedDraftInvalidatesApproval() {
  var workspace = new OntologyWorkspaceEntity(UUID.randomUUID(),"Asset","urn:asset:",null,"{}");
  workspace.submitForReview();
  workspace.review(true,"Approved");
  workspace.updateModelJson("{\"classes\":[],\"properties\":[]}");
  assertEquals("DRAFT",workspace.getWorkflowStatus());
  assertNull(workspace.getReviewComment());
 }
 @Test void submitterCannotReviewOwnSubmission() {
  var workspace = new OntologyWorkspaceEntity(UUID.randomUUID(),"Asset","urn:asset:",null,"{}");
  workspace.submitForReview("alice");
  assertThrows(IllegalStateException.class, () -> workspace.review(true,"Looks good","alice"));
  workspace.review(true,"Looks good","bob");
  assertEquals("bob", workspace.getReviewedBy());
 }
 @Test void cannotPublishWithoutApproval() {
  var workspace = new OntologyWorkspaceEntity(UUID.randomUUID(),"Asset","urn:asset:",null,"{}");
  assertThrows(IllegalStateException.class,workspace::markPublished);
 }
}
