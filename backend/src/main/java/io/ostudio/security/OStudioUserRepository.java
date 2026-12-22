package io.ostudio.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OStudioUserRepository extends JpaRepository<OStudioUserEntity, UUID> {
    Optional<OStudioUserEntity> findByUsername(String username);
    boolean existsByUsername(String username);
    long countByRoleAndEnabledTrue(String role);
}