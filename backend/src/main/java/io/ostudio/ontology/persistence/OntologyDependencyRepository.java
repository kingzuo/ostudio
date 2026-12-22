package io.ostudio.ontology.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OntologyDependencyRepository extends JpaRepository<OntologyDependencyEntity, UUID> {
    List<OntologyDependencyEntity> findBySourceOntologyIdOrderByCreatedAtAsc(UUID sourceOntologyId);
    List<OntologyDependencyEntity> findAllByOrderByCreatedAtAsc();
    Optional<OntologyDependencyEntity> findByIdAndSourceOntologyId(UUID id, UUID sourceOntologyId);
    boolean existsBySourceOntologyIdAndTargetOntologyId(UUID sourceOntologyId, UUID targetOntologyId);
    boolean existsByTargetOntologyId(UUID targetOntologyId);
    void deleteAllBySourceOntologyId(UUID sourceOntologyId);
}
