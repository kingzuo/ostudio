package io.ostudio.security;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ostudio_user")
public class OStudioUserEntity {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 80) private String username;
    @Column(name = "password_hash", nullable = false, length = 100) private String passwordHash;
    @Column(nullable = false, length = 20) private String role;
    @Column(nullable = false) private boolean enabled = true;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    protected OStudioUserEntity() {}
    public OStudioUserEntity(String username, String passwordHash, String role) {
        this.id = UUID.randomUUID(); this.username = username; this.passwordHash = passwordHash; this.role = role;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public void updateAccess(String role, boolean enabled) { this.role = role; this.enabled = enabled; }
    public void changePassword(String passwordHash) { this.passwordHash = passwordHash; }
}