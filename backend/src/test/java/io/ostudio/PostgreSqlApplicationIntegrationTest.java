package io.ostudio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "ostudio.bootstrap-admin.username=integration-admin",
    "ostudio.bootstrap-admin.password=integration-admin-password-2026",
    "ostudio.storage.tdb2.location=target/ostudio-integration-tdb2"
})
class PostgreSqlApplicationIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("ostudio")
        .withUsername("ostudio")
        .withPassword("integration-db-password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;

    private TestRestTemplate admin() {
        return new TestRestTemplate("integration-admin", "integration-admin-password-2026");
    }

    private String url(String path) { return "http://localhost:" + port + path; }

    @Test
    void migrationsAuthenticationRbacUserLifecycleAndAuditWorkAgainstPostgres() throws Exception {
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success = true", Integer.class))
            .isGreaterThanOrEqualTo(5);
        TestRestTemplate unauthenticated = new TestRestTemplate();
        assertThat(unauthenticated.getForEntity(url("/api/auth/me"), String.class).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> users = admin().getForEntity(url("/api/admin/users"), String.class);
        assertThat(users.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(users.getBody()).contains("integration-admin", "ADMIN", "enabled");
        ResponseEntity<String> selfDemotion = admin().exchange(url("/api/admin/users/integration-admin"),
            HttpMethod.PUT, new HttpEntity<>(Map.of("role", "MODELER", "enabled", true), headers), String.class);
        assertThat(selfDemotion.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<String> createdUser = admin().postForEntity(url("/api/admin/users"),
            new HttpEntity<>(Map.of("username", "integration-reviewer", "password", "reviewer-password-2026", "role", "REVIEWER"), headers),
            String.class);
        assertThat(createdUser.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(createdUser.getBody()).contains("integration-reviewer", "REVIEWER");

        TestRestTemplate reviewer = new TestRestTemplate("integration-reviewer", "reviewer-password-2026");
        assertThat(reviewer.getForEntity(url("/api/auth/me"), String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reviewer.postForEntity(url("/api/ontologies"),
            new HttpEntity<>(Map.of("name", "Forbidden", "namespace", "urn:forbidden:"), headers), String.class)
            .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(reviewer.getForEntity(url("/api/ontologies"), String.class).getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> createdOntology = admin().postForEntity(url("/api/ontologies"),
            new HttpEntity<>(Map.of("name", "Integration Ontology", "namespace", "urn:integration:"), headers), String.class);
        assertThat(createdOntology.getStatusCode()).isEqualTo(HttpStatus.OK);
        String ontologyId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(createdOntology.getBody()).get("id").asText();

        ResponseEntity<String> events = admin().getForEntity(url("/api/ontologies/" + ontologyId + "/audit-events"), String.class);
        assertThat(events.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(events.getBody()).contains("CREATE", "integration-admin");
        assertThat(admin().getForEntity(url("/api/ontologies/" + ontologyId + "/model"), String.class)
            .getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> secondOntology = admin().postForEntity(url("/api/ontologies"),
            new HttpEntity<>(Map.of("name", "Dependency Target", "namespace", "urn:dependency-target:"), headers), String.class);
        assertThat(secondOntology.getStatusCode()).isEqualTo(HttpStatus.OK);
        String targetId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
            .readTree(secondOntology.getBody()).get("id").asText();
        ResponseEntity<String> dependency = admin().postForEntity(url("/api/ontologies/" + ontologyId + "/dependencies"),
            new HttpEntity<>(Map.of("targetOntologyId", targetId, "dependencyType", "IMPORT", "namespacePrefix", "target"), headers),
            String.class);
        assertThat(dependency.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dependency.getBody()).contains("IMPORT", targetId, "Dependency Target");
        ResponseEntity<String> dependencyGraph = admin().getForEntity(url("/api/ontologies/" + ontologyId + "/dependency-graph"), String.class);
        assertThat(dependencyGraph.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dependencyGraph.getBody()).contains(ontologyId, targetId);
        ResponseEntity<String> cycle = admin().postForEntity(url("/api/ontologies/" + targetId + "/dependencies"),
            new HttpEntity<>(Map.of("targetOntologyId", ontologyId, "dependencyType", "EXTEND"), headers), String.class);
        assertThat(cycle.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cycle.getBody()).contains("cycle");

        assertThrows(DataAccessException.class, () ->
            jdbc.update("UPDATE ontology_audit_event SET details = '{}' WHERE ontology_id = ?",
                java.util.UUID.fromString(ontologyId)));

        admin().put(url("/api/admin/users/integration-reviewer"),
            new HttpEntity<>(Map.of("role", "VIEWER", "enabled", true), headers));
        ResponseEntity<String> changedUser = admin().getForEntity(url("/api/admin/users"), String.class);
        assertThat(changedUser.getBody()).contains("integration-reviewer", "VIEWER");

        admin().postForEntity(url("/api/admin/users/integration-reviewer/password"),
            new HttpEntity<>(Map.of("password", "reviewer-password-reset-2026"), headers), String.class);
        TestRestTemplate resetReviewer = new TestRestTemplate("integration-reviewer", "reviewer-password-reset-2026");
        assertThat(resetReviewer.getForEntity(url("/api/auth/me"), String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        admin().put(url("/api/admin/users/integration-reviewer"),
            new HttpEntity<>(Map.of("role", "VIEWER", "enabled", false), headers));
        assertThat(resetReviewer.getForEntity(url("/api/auth/me"), String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
