package io.ostudio.ontology.domain;

import java.time.Instant;
import java.util.UUID;

public record OntologyVersionSummary(UUID id,UUID ontologyId,int versionNumber,String label,Instant createdAt) {}
