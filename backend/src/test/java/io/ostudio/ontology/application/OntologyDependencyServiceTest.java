package io.ostudio.ontology.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.domain.OntologyDependencyType;
import io.ostudio.ontology.persistence.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class OntologyDependencyServiceTest {
    @Test
    void resolvesTransitivePublishedLocksInDependencyFirstOrder() throws Exception {
        var workspaces = mock(OntologyWorkspaceRepository.class);
        var dependencies = mock(OntologyDependencyRepository.class);
        var versions = mock(OntologyVersionRepository.class);
        var jdbc = mock(JdbcTemplate.class);
        var audit = mock(AuditService.class);
        UUID rootId = UUID.randomUUID(), middleId = UUID.randomUUID(), leafId = UUID.randomUUID();
        UUID middleVersionId = UUID.randomUUID(), leafVersionId = UUID.randomUUID();
        var root = new OntologyWorkspaceEntity(rootId, "Root", "urn:root:", null, "{}");
        var middle = new OntologyWorkspaceEntity(middleId, "Middle", "urn:middle:", null, "{}");
        var leaf = new OntologyWorkspaceEntity(leafId, "Leaf", "urn:leaf:", null, "{}");
        var leafVersion = new OntologyVersionEntity(leafVersionId, leafId, 3, "leaf-v3", "{}", "leaf turtle", "[]");
        String middleManifest = "[{\"ontologyId\":\"" + leafId + "\",\"ontologyName\":\"Leaf\",\"versionId\":\"" +
            leafVersionId + "\",\"versionNumber\":3,\"turtleSha256\":\"" + sha256("leaf turtle") +
            "\",\"dependencyType\":\"IMPORT\",\"depth\":0}]";
        var middleVersion = new OntologyVersionEntity(middleVersionId, middleId, 2, "middle-v2", "{}", "middle turtle", middleManifest);
        var rootDependency = new OntologyDependencyEntity(UUID.randomUUID(), rootId, middleId,
            OntologyDependencyType.IMPORT, null, "mid", "admin");
        when(workspaces.findById(rootId)).thenReturn(Optional.of(root));
        when(workspaces.findById(middleId)).thenReturn(Optional.of(middle));
        when(workspaces.findById(leafId)).thenReturn(Optional.of(leaf));
        when(dependencies.findBySourceOntologyIdOrderByCreatedAtAsc(rootId)).thenReturn(List.of(rootDependency));
        when(versions.findTopByOntologyIdOrderByVersionNumberDesc(middleId)).thenReturn(Optional.of(middleVersion));
        when(versions.findByIdAndOntologyId(leafVersionId, leafId)).thenReturn(Optional.of(leafVersion));
        var service = new OntologyDependencyService(workspaces, dependencies, versions, jdbc, audit, new ObjectMapper());

        var manifest = new ObjectMapper().readTree(service.resolveLockManifest(rootId));
        assertEquals(2, manifest.size());
        assertEquals(leafId.toString(), manifest.get(0).get("ontologyId").asText());
        assertEquals(middleId.toString(), manifest.get(1).get("ontologyId").asText());
        assertEquals(2, manifest.get(0).get("depth").asInt());
        assertEquals(1, manifest.get(1).get("depth").asInt());
    }

    private String sha256(String value) throws Exception {
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
            .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
