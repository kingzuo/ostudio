package io.ostudio.ontology.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.ostudio.audit.AuditService;
import io.ostudio.ontology.domain.*;
import io.ostudio.ontology.persistence.*;
import io.ostudio.ontology.engine.OntologyEnginePort;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OntologyDependencyService {
    public record UpsertDependencyRequest(UUID targetOntologyId, OntologyDependencyType dependencyType,
                                           UUID lockedVersionId, String namespacePrefix) {}
    public record DependencyLock(UUID ontologyId, String ontologyName, UUID versionId,
                                 int versionNumber, String turtleSha256,
                                 OntologyDependencyType dependencyType, int depth) {}
    public record SemanticView(UUID rootOntologyId, UUID rootVersionId, int rootVersionNumber,
                               List<DependencyLock> dependencyLocks, String turtle) {}
    private final OntologyWorkspaceRepository workspaces;
    private final OntologyDependencyRepository dependencies;
    private final OntologyVersionRepository versions;
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final ObjectMapper mapper;

    public OntologyDependencyService(OntologyWorkspaceRepository workspaces,
            OntologyDependencyRepository dependencies, OntologyVersionRepository versions,
            JdbcTemplate jdbc, AuditService audit, ObjectMapper mapper) {
        this.workspaces = workspaces; this.dependencies = dependencies; this.versions = versions;
        this.jdbc = jdbc; this.audit = audit; this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<OntologyDependencyView> list(UUID sourceId) {
        requireWorkspace(sourceId);
        return dependencies.findBySourceOntologyIdOrderByCreatedAtAsc(sourceId).stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public OntologyDependencyGraph graph(UUID rootId) {
        requireWorkspace(rootId);
        Map<UUID, OntologyWorkspaceEntity> nodes = new LinkedHashMap<>();
        List<OntologyDependencyGraph.Edge> edges = new ArrayList<>();
        Deque<UUID> queue = new ArrayDeque<>(); queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID current = queue.removeFirst();
            if (nodes.containsKey(current)) continue;
            OntologyWorkspaceEntity workspace = requireWorkspace(current); nodes.put(current, workspace);
            for (OntologyDependencyEntity dependency : dependencies.findBySourceOntologyIdOrderByCreatedAtAsc(current)) {
                edges.add(toEdge(dependency));
                if (!nodes.containsKey(dependency.getTargetOntologyId())) queue.addLast(dependency.getTargetOntologyId());
            }
        }
        return new OntologyDependencyGraph(nodes.values().stream()
            .map(w -> new OntologyDependencyGraph.Node(w.getId(), w.getName(), w.getNamespace())).toList(), List.copyOf(edges));
    }

    @Transactional
    public OntologyDependencyView add(UUID sourceId, String actorName, UpsertDependencyRequest request) {
        validateRequest(request); lockDependencyGraph();
        UUID targetId = request.targetOntologyId();
        requireWorkspace(sourceId); requireWorkspace(targetId); validateNoSelfDependency(sourceId, targetId);
        validateVersion(targetId, request.lockedVersionId());
        if (dependencies.existsBySourceOntologyIdAndTargetOntologyId(sourceId, targetId))
            throw new IllegalArgumentException("Dependency already exists");
        ensureAcyclic(sourceId, targetId);
        var entity = dependencies.saveAndFlush(new OntologyDependencyEntity(UUID.randomUUID(), sourceId, targetId,
            request.dependencyType(), request.lockedVersionId(), normalizePrefix(request.namespacePrefix()),
            actorName == null ? "system" : actorName));
        audit.record(sourceId, "ADD_DEPENDENCY", auditDetails(entity));
        return toView(entity);
    }

    @Transactional
    public OntologyDependencyView update(UUID sourceId, UUID dependencyId, String actorName, UpsertDependencyRequest request) {
        validateRequest(request); lockDependencyGraph(); requireWorkspace(sourceId);
        var entity = dependencies.findByIdAndSourceOntologyId(dependencyId, sourceId)
            .orElseThrow(() -> new IllegalArgumentException("Dependency not found"));
        if (!entity.getTargetOntologyId().equals(request.targetOntologyId()))
            throw new IllegalArgumentException("The target ontology of an existing dependency cannot be changed");
        validateVersion(entity.getTargetOntologyId(), request.lockedVersionId());
        entity.update(request.dependencyType(), request.lockedVersionId(), normalizePrefix(request.namespacePrefix()));
        var saved = dependencies.saveAndFlush(entity);
        audit.record(sourceId, "UPDATE_DEPENDENCY", auditDetails(saved));
        return toView(saved);
    }

    @Transactional
    public void remove(UUID sourceId, UUID dependencyId) {
        lockDependencyGraph(); requireWorkspace(sourceId);
        var entity = dependencies.findByIdAndSourceOntologyId(dependencyId, sourceId)
            .orElseThrow(() -> new IllegalArgumentException("Dependency not found"));
        dependencies.delete(entity);
        audit.record(sourceId, "REMOVE_DEPENDENCY", "{\"dependencyId\":\"" + dependencyId + "\"}");
    }

    @Transactional(readOnly = true)
    public String resolveLockManifest(UUID sourceId) {
        requireWorkspace(sourceId);
        LinkedHashMap<UUID, DependencyLock> resolved = new LinkedHashMap<>();
        resolveDependencies(sourceId, 1, new LinkedHashSet<>(List.of(sourceId)), resolved);
        try { return mapper.writeValueAsString(List.copyOf(resolved.values())); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Could not serialize dependency lock manifest", ex); }
    }

    @Transactional(readOnly = true)
    public SemanticView semanticView(UUID sourceId, OntologyEnginePort engine) {
        OntologyWorkspaceEntity root = requireWorkspace(sourceId);
        OntologyVersionEntity rootVersion = versions.findTopByOntologyIdOrderByVersionNumberDesc(sourceId)
            .orElseThrow(() -> new IllegalStateException("Ontology has no published version"));
        List<DependencyLock> locks = readManifest(rootVersion.getDependencyManifestJson());
        List<String> graphs = new ArrayList<>();
        for (DependencyLock lock : locks) {
            OntologyVersionEntity dependencyVersion = versions.findByIdAndOntologyId(lock.versionId(), lock.ontologyId())
                .orElseThrow(() -> new IllegalStateException("Locked dependency version is missing: " + lock.versionId()));
            if (!sha256(dependencyVersion.getTurtle()).equals(lock.turtleSha256()))
                throw new IllegalStateException("Locked dependency checksum mismatch: " + lock.versionId());
            graphs.add(dependencyVersion.getTurtle());
        }
        graphs.add(rootVersion.getTurtle());
        return new SemanticView(root.getId(), rootVersion.getId(), rootVersion.getVersionNumber(),
            locks, engine.composeTurtle(graphs));
    }

    private void resolveDependencies(UUID sourceId, int depth, LinkedHashSet<UUID> path,
                                     LinkedHashMap<UUID, DependencyLock> resolved) {
        for (OntologyDependencyEntity dependency : dependencies.findBySourceOntologyIdOrderByCreatedAtAsc(sourceId)) {
            UUID targetId = dependency.getTargetOntologyId();
            if (path.contains(targetId)) throw new IllegalStateException("Dependency cycle encountered while resolving " + targetId);
            OntologyVersionEntity version = dependency.getLockedVersionId() != null
                ? versions.findByIdAndOntologyId(dependency.getLockedVersionId(), targetId)
                    .orElseThrow(() -> new IllegalStateException("Locked dependency version does not belong to target ontology"))
                : versions.findTopByOntologyIdOrderByVersionNumberDesc(targetId)
                    .orElseThrow(() -> new IllegalStateException("Dependency has no published version: " + targetId));
            OntologyWorkspaceEntity target = requireWorkspace(targetId);
            LinkedHashSet<UUID> nextPath = new LinkedHashSet<>(path);
            nextPath.add(targetId);
            expandPublishedManifest(version, depth + 1, nextPath, resolved);
            resolved.putIfAbsent(version.getId(), new DependencyLock(target.getId(), target.getName(),
                version.getId(), version.getVersionNumber(), sha256(version.getTurtle()),
                dependency.getDependencyType(), depth));
        }
    }

    private void expandPublishedManifest(OntologyVersionEntity parentVersion, int depth,
                                         LinkedHashSet<UUID> path,
                                         LinkedHashMap<UUID, DependencyLock> resolved) {
        for (DependencyLock nested : readManifest(parentVersion.getDependencyManifestJson())) {
            if (path.contains(nested.ontologyId()))
                throw new IllegalStateException("Dependency cycle found in published lock manifest");
            OntologyVersionEntity nestedVersion = versions.findByIdAndOntologyId(nested.versionId(), nested.ontologyId())
                .orElseThrow(() -> new IllegalStateException("Transitive locked dependency version is missing"));
            if (!sha256(nestedVersion.getTurtle()).equals(nested.turtleSha256()))
                throw new IllegalStateException("Transitive dependency checksum mismatch");
            LinkedHashSet<UUID> nextPath = new LinkedHashSet<>(path);
            nextPath.add(nested.ontologyId());
            expandPublishedManifest(nestedVersion, depth + 1, nextPath, resolved);
            resolved.putIfAbsent(nested.versionId(), new DependencyLock(nested.ontologyId(), nested.ontologyName(),
                nested.versionId(), nested.versionNumber(), nested.turtleSha256(), nested.dependencyType(), depth));
        }
    }

    private List<DependencyLock> readManifest(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return mapper.readValue(json, mapper.getTypeFactory().constructCollectionType(List.class, DependencyLock.class));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Published dependency lock manifest is invalid", ex);
        }
    }

    private void ensureAcyclic(UUID sourceId, UUID targetId) {
        Map<UUID, List<UUID>> adjacency = new HashMap<>();
        for (OntologyDependencyEntity dependency : dependencies.findAllByOrderByCreatedAtAsc())
            adjacency.computeIfAbsent(dependency.getSourceOntologyId(), ignored -> new ArrayList<>()).add(dependency.getTargetOntologyId());
        Deque<UUID> stack = new ArrayDeque<>(); Set<UUID> visited = new HashSet<>(); stack.push(targetId);
        while (!stack.isEmpty()) {
            UUID current = stack.pop();
            if (current.equals(sourceId)) throw new IllegalArgumentException("Dependency would create a cycle");
            if (visited.add(current)) adjacency.getOrDefault(current, List.of()).forEach(stack::push);
        }
    }
    private void validateNoSelfDependency(UUID sourceId, UUID targetId) {
        if (sourceId.equals(targetId)) throw new IllegalArgumentException("An ontology cannot depend on itself");
    }
    private void validateVersion(UUID targetId, UUID versionId) {
        if (versionId != null && versions.findByIdAndOntologyId(versionId, targetId).isEmpty())
            throw new IllegalArgumentException("Locked version must belong to the target ontology");
    }
    private void validateRequest(UpsertDependencyRequest request) {
        if (request == null || request.targetOntologyId() == null || request.dependencyType() == null)
            throw new IllegalArgumentException("Target ontology and dependency type are required");
    }
    private void lockDependencyGraph() { jdbc.execute("LOCK TABLE ontology_dependency IN SHARE ROW EXCLUSIVE MODE"); }
    private OntologyWorkspaceEntity requireWorkspace(UUID id) {
        return workspaces.findById(id).orElseThrow(() -> new OntologyNotFoundException(id));
    }
    private OntologyDependencyView toView(OntologyDependencyEntity entity) {
        var target = requireWorkspace(entity.getTargetOntologyId());
        Integer versionNumber = entity.getLockedVersionId() == null ? null :
            versions.findByIdAndOntologyId(entity.getLockedVersionId(), entity.getTargetOntologyId())
                .map(OntologyVersionEntity::getVersionNumber).orElse(null);
        return new OntologyDependencyView(entity.getId(), entity.getSourceOntologyId(), entity.getTargetOntologyId(),
            target.getName(), target.getNamespace(), entity.getDependencyType(), entity.getLockedVersionId(),
            versionNumber, entity.getNamespacePrefix(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
    private OntologyDependencyGraph.Edge toEdge(OntologyDependencyEntity entity) {
        Integer versionNumber = entity.getLockedVersionId() == null ? null :
            versions.findByIdAndOntologyId(entity.getLockedVersionId(), entity.getTargetOntologyId())
                .map(OntologyVersionEntity::getVersionNumber).orElse(null);
        return new OntologyDependencyGraph.Edge(entity.getSourceOntologyId(), entity.getTargetOntologyId(),
            entity.getDependencyType(), entity.getLockedVersionId(), versionNumber);
    }
    private String normalizePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) return null;
        String value = prefix.trim();
        if (!value.matches("[A-Za-z][A-Za-z0-9_-]{0,79}"))
            throw new IllegalArgumentException("Namespace prefix must be a valid prefix name");
        return value;
    }
    private String auditDetails(OntologyDependencyEntity entity) {
        return "{\"dependencyId\":\"" + entity.getId() + "\",\"targetOntologyId\":\"" +
            entity.getTargetOntologyId() + "\",\"dependencyType\":\"" + entity.getDependencyType() + "\"}";
    }
    private String sha256(String value) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
