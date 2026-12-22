package io.ostudio.ontology.application;

import io.ostudio.ontology.engine.OntologyReasoningPort;
import io.ostudio.ontology.engine.ReasoningResult;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Executes reasoning against the current UOM projection without changing the draft. */
@Service
public class OntologyReasoningService {
    private final OntologyService ontologyService;
    private final OntologyReasoningPort reasoningPort;
    public OntologyReasoningService(OntologyService ontologyService, OntologyReasoningPort reasoningPort) {
        this.ontologyService = ontologyService;
        this.reasoningPort = reasoningPort;
    }
    public ReasoningResult reasonRdfs(UUID ontologyId, String dataTurtle) {
        return reasoningPort.reasonRdfs(ontologyService.exportTurtle(ontologyId), dataTurtle);
    }
}
