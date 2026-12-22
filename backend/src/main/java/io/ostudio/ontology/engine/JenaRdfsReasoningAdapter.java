package io.ostudio.ontology.engine;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.apache.jena.rdf.model.InfModel;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.rdf.model.StmtIterator;
import org.apache.jena.reasoner.ReasonerRegistry;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.springframework.stereotype.Component;

/** Apache Jena implementation of the platform RDFS reasoning port. */
@Component
public class JenaRdfsReasoningAdapter implements OntologyReasoningPort {
    @Override
    public ReasoningResult reasonRdfs(String schemaTurtle, String dataTurtle) {
        if (schemaTurtle == null || schemaTurtle.isBlank()) throw new IllegalArgumentException("Ontology schema must not be blank");
        if (dataTurtle == null || dataTurtle.isBlank()) throw new IllegalArgumentException("Instance data graph must not be blank");
        Model asserted = ModelFactory.createDefaultModel();
        InfModel inferred = null;
        try {
            RDFDataMgr.read(asserted, new ByteArrayInputStream(schemaTurtle.getBytes(StandardCharsets.UTF_8)), Lang.TURTLE);
            RDFDataMgr.read(asserted, new ByteArrayInputStream(dataTurtle.getBytes(StandardCharsets.UTF_8)), Lang.TURTLE);
            inferred = ModelFactory.createInfModel(ReasonerRegistry.getRDFSReasoner(), asserted);
            inferred.prepare();
            List<ReasonedStatement> derived = new ArrayList<>();
            StmtIterator iterator = inferred.listStatements();
            try {
                while (iterator.hasNext()) {
                    Statement statement = iterator.nextStatement();
                    if (!asserted.contains(statement)) derived.add(toResult(statement));
                }
            } finally { iterator.close(); }
            derived.sort(Comparator.comparing(ReasonedStatement::subject).thenComparing(ReasonedStatement::predicate).thenComparing(ReasonedStatement::object).thenComparing(ReasonedStatement::objectType));
            return new ReasoningResult(asserted.size(), derived.size(), derived);
        } finally {
            if (inferred != null) inferred.close();
            asserted.close();
        }
    }
    private ReasonedStatement toResult(Statement statement) {
        RDFNode object = statement.getObject();
        if (object.isURIResource()) return new ReasonedStatement(statement.getSubject().toString(), statement.getPredicate().getURI(), object.asResource().getURI(), "URI", null, null);
        if (object.isAnon()) return new ReasonedStatement(statement.getSubject().toString(), statement.getPredicate().getURI(), object.asResource().getId().getLabelString(), "BLANK_NODE", null, null);
        var literal = object.asLiteral();
        return new ReasonedStatement(statement.getSubject().toString(), statement.getPredicate().getURI(), literal.getLexicalForm(), "LITERAL", literal.getDatatypeURI(), literal.getLanguage());
    }
}
