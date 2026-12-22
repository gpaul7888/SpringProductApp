package com.company.project.auth.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * JPA entity. Entities stay classes (JPA needs a no-arg constructor and mutable state);
 * records are used for everything that crosses the API boundary.
 */
/**
 * FILE ROLE: JPA entity representing one row in auth_db.app_user.
 * WHY IT EXISTS: Models user identity, hashed password, role, and audit timestamps;
 * kept package-private/entity-only so API boundaries expose UserResponse instead.
 *
 * CONNECTIONS:
 * - Schema defined by db/migration/V1__create_app_user.sql (ddl-auto=validate).
 * - Audit fields filled by config/JpaConfig.java (@EnableJpaAuditing).
 * - Persisted/queried by UserRepository; converted to UserResponse for callers.
 * - User UUID `id` becomes the JWT `sub` claim in auth/TokenService.java and
 *   product_db.product.owner_id in product-service.
 *
 * CRUD DATA FLOW (user entity model):
 * - PREVIOUS FILE: auth/AuthService.java (signup) / user/UserRepository.java (load)
 * - NEXT FILE:     user/UserRepository.java -> auth_db.app_user (V1__create_app_user.sql)
 * - RETURN FLOW:   user/UserResponse.java & auth/TokenService.java
 */
@Entity
@Table(name = "app_user")
@EntityListeners(AuditingEntityListener.class)
public class AppUser {

    // Primary key auto-generated as a UUIDv4 before INSERT.
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Lower-cased unique email address (unique constraint enforced by V1 index).
    @Column(nullable = false)
    private String email;

    // User's display name (maps to snake_case full_name column).
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    // Encoded password hash (never copied into UserResponse).
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    // Store enum as readable text ("USER" / "ADMIN") instead of fragile ordinal integers.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Auto-set once on INSERT by AuditingEntityListener (never overwritten on UPDATE).
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Auto-updated on every INSERT and UPDATE by AuditingEntityListener.
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AppUser() {
        // for JPA
    }

    public AppUser(String email, String fullName, String passwordHash, Role role) {
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
