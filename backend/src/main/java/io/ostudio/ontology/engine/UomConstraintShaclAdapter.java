package io.ostudio.ontology.engine;

import io.ostudio.ontology.domain.*;
import java.io.StringWriter;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.ResourceFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.vocabulary.RDF;
import org.springframework.stereotype.Component;

/** Projects engine-independent UOM constraints into executable SHACL shapes. */
@Component
public class UomConstraintShaclAdapter {
    private static final String SH = "http://www.w3.org/ns/shacl#";
    private static final String XSD = "http://www.w3.org/2001/XMLSchema#";

    public String toShapesTurtle(OntologyModel uom) {
        Model shapes = ModelFactory.createDefaultModel();
        try {
            shapes.setNsPrefix("sh", SH);
            shapes.setNsPrefix("xsd", XSD);
            shapes.setNsPrefix("uom", "https://ostudio.io/vocab/constraint#");
            for (OntologyConstraint constraint : uom.constraints()) {
                var nodeShape = shapes.createResource(constraint.uri() + "/shape");
                nodeShape.addProperty(RDF.type, shapes.createResource(SH + "NodeShape"));
                nodeShape.addProperty(shapes.createProperty(SH, "targetClass"), shapes.createResource(constraint.targetClassUri()));
                var propertyShape = shapes.createResource();
                propertyShape.addProperty(shapes.createProperty(SH, "path"), shapes.createResource(constraint.targetPropertyUri()));
                nodeShape.addProperty(shapes.createProperty(SH, "property"), propertyShape);
                propertyShape.addProperty(shapes.createProperty(SH, "severity"), shapes.createResource(severityUri(constraint.severity())));
                if (!constraint.message().isBlank())
                    propertyShape.addProperty(shapes.createProperty(SH, "message"), constraint.message());
                applyOperator(shapes, propertyShape, constraint.kind(), constraint.parameters());
            }
            StringWriter out = new StringWriter();
            RDFDataMgr.write(out, shapes, Lang.TURTLE);
            return out.toString();
        } finally {
            shapes.close();
        }
    }

    private void applyOperator(Model model, org.apache.jena.rdf.model.Resource shape,
            ConstraintKind kind, Map<String, String> parameters) {
        switch (kind) {
            case REQUIRED -> integer(model, shape, "minCount", 1);
            case MIN_COUNT -> integer(model, shape, "minCount", parameters.get("value"));
            case MAX_COUNT -> integer(model, shape, "maxCount", parameters.get("value"));
            case DATATYPE -> resource(model, shape, "datatype", parameters.get("datatypeUri"));
            case CLASS -> resource(model, shape, "class", parameters.get("classUri"));
            case PATTERN -> literal(model, shape, "pattern", parameters.get("pattern"));
            case MIN_LENGTH -> integer(model, shape, "minLength", parameters.get("value"));
            case MAX_LENGTH -> integer(model, shape, "maxLength", parameters.get("value"));
            case MIN_INCLUSIVE -> decimal(model, shape, "minInclusive", parameters.get("value"));
            case MAX_INCLUSIVE -> decimal(model, shape, "maxInclusive", parameters.get("value"));
        }
    }

    private void integer(Model model, org.apache.jena.rdf.model.Resource shape, String predicate, int value) {
        integer(model, shape, predicate, Integer.toString(value));
    }
    private void integer(Model model, org.apache.jena.rdf.model.Resource shape, String predicate, String value) {
        shape.addLiteral(model.createProperty(SH, predicate),
                ResourceFactory.createTypedLiteral(value, org.apache.jena.datatypes.xsd.XSDDatatype.XSDinteger));
    }
    private void decimal(Model model, org.apache.jena.rdf.model.Resource shape, String predicate, String value) {
        shape.addLiteral(model.createProperty(SH, predicate),
                ResourceFactory.createTypedLiteral(value, org.apache.jena.datatypes.xsd.XSDDatatype.XSDdecimal));
    }
    private void literal(Model model, org.apache.jena.rdf.model.Resource shape, String predicate, String value) {
        shape.addProperty(model.createProperty(SH, predicate), value);
    }
    private void resource(Model model, org.apache.jena.rdf.model.Resource shape, String predicate, String uri) {
        shape.addProperty(model.createProperty(SH, predicate), model.createResource(uri));
    }
    private String severityUri(ConstraintSeverity severity) {
        return SH + switch (severity) {
            case INFO -> "Info";
            case WARNING -> "Warning";
            case VIOLATION -> "Violation";
        };
    }
}
