package io.ostudio.ontology.persistence;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OntologyWorkspaceRepository extends JpaRepository<OntologyWorkspaceEntity,UUID> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select w from OntologyWorkspaceEntity w where w.id = :id")
 Optional<OntologyWorkspaceEntity> findByIdForUpdate(@Param("id") UUID id);
}
