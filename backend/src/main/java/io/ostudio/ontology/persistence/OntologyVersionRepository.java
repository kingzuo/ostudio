package io.ostudio.ontology.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OntologyVersionRepository extends JpaRepository<OntologyVersionEntity,UUID> {
 List<OntologyVersionEntity> findByOntologyIdOrderByVersionNumberDesc(UUID ontologyId);
 Optional<OntologyVersionEntity> findByIdAndOntologyId(UUID id,UUID ontologyId);
 Optional<OntologyVersionEntity> findTopByOntologyIdOrderByVersionNumberDesc(UUID ontologyId);
 void deleteAllByOntologyId(UUID ontologyId);
}
