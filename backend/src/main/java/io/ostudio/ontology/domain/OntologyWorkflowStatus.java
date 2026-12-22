package io.ostudio.ontology.domain;

import java.time.Instant;
import java.util.UUID;

public record OntologyWorkflowStatus(
    UUID ontologyId,
    String status,
    String reviewComment,
    Instant submittedAt,
    Instant reviewedAt
) {}
