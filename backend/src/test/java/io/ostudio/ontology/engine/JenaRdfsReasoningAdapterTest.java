package io.ostudio.ontology.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class JenaRdfsReasoningAdapterTest {
    private final JenaRdfsReasoningAdapter adapter = new JenaRdfsReasoningAdapter();
    @Test void infersTypesThroughSubclassDomainAndRange() {
        String turtle = """
                @prefix ex: <https://example.org/asset#> .
                @prefix rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
                @prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                ex:Asset a owl:Class .
                ex:Machine a owl:Class ; rdfs:subClassOf ex:Asset .
                ex:Site a owl:Class .
                ex:locatedAt a owl:ObjectProperty ; rdfs:domain ex:Asset ; rdfs:range ex:Site .
                ex:machine-001 ex:locatedAt ex:site-001 .
                """;
        var result = adapter.reasonRdfs(turtle, "ex:machine-001 ex:locatedAt ex:site-001 .");
        assertTrue(result.assertedStatementCount() > 0);
        assertTrue(result.inferredStatementCount() > 0);
        assertTrue(result.statements().stream().anyMatch(s -> s.subject().equals("https://example.org/asset#machine-001") && s.predicate().equals("http://www.w3.org/1999/02/22-rdf-syntax-ns#type") && s.object().equals("https://example.org/asset#Asset")));
        assertTrue(result.statements().stream().anyMatch(s -> s.subject().equals("https://example.org/asset#site-001") && s.predicate().equals("http://www.w3.org/1999/02/22-rdf-syntax-ns#type") && s.object().equals("https://example.org/asset#Site")));
    }
    @Test void excludesAssertedStatementsFromDerivedResults() {
        String schema = "@prefix ex: <https://example.org/> .";
        String data = "@prefix ex: <https://example.org/> . ex:a ex:relatedTo ex:b .";
        var result = adapter.reasonRdfs(schema, data);
        assertFalse(result.statements().stream().anyMatch(s -> s.subject().equals("https://example.org/a") && s.predicate().equals("https://example.org/relatedTo") && s.object().equals("https://example.org/b")));
    }
    @Test void rejectsBlankSchemaOrData() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> adapter.reasonRdfs(" ", "ex:a ex:p ex:b ."));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> adapter.reasonRdfs("@prefix ex: <https://example.org/> .", " "));
    }
}
