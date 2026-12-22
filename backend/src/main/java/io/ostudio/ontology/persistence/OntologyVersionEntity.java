package io.ostudio.ontology.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="ontology_version",uniqueConstraints=@UniqueConstraint(name="uk_ontology_version_number",columnNames={"ontology_id","version_number"}))
public class OntologyVersionEntity {
 @Id private UUID id;
 @Column(name="ontology_id",nullable=false) private UUID ontologyId;
 @Column(name="version_number",nullable=false) private int versionNumber;
 @Column(nullable=false,length=240) private String label;
 @Column(name="snapshot_json",nullable=false,columnDefinition="text") private String snapshotJson;
 @Column(nullable=false,columnDefinition="text") private String turtle;
 @Column(name="dependency_manifest_json",nullable=false,columnDefinition="text") private String dependencyManifestJson="[]";
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 protected OntologyVersionEntity() {}
 public OntologyVersionEntity(UUID id,UUID ontologyId,int versionNumber,String label,String snapshotJson,String turtle){this(id,ontologyId,versionNumber,label,snapshotJson,turtle,"[]");}
 public OntologyVersionEntity(UUID id,UUID ontologyId,int versionNumber,String label,String snapshotJson,String turtle,String dependencyManifestJson){this.id=id;this.ontologyId=ontologyId;this.versionNumber=versionNumber;this.label=label;this.snapshotJson=snapshotJson;this.turtle=turtle;this.dependencyManifestJson=dependencyManifestJson;}
 @PrePersist void onCreate(){if(createdAt==null)createdAt=Instant.now();}
 public UUID getId(){return id;} public UUID getOntologyId(){return ontologyId;} public int getVersionNumber(){return versionNumber;} public String getLabel(){return label;} public String getSnapshotJson(){return snapshotJson;} public String getTurtle(){return turtle;} public String getDependencyManifestJson(){return dependencyManifestJson;} public Instant getCreatedAt(){return createdAt;}
}
