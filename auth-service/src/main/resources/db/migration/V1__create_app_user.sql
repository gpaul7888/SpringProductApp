-- =============================================================================
-- FILE ROLE: Flyway migration creating auth_db's app_user table.
-- WHY IT EXISTS: Source of truth for user schema; Hibernate uses ddl-auto=validate
-- so AppUser.java must match these exact columns and types.
-- CONNECTIONS:
--   - Executed automatically at auth-service startup (configured in application.yml).
--   - Mapped by user/AppUser.java and queried via user/UserRepository.java.
--   - User UUID id is copied into JWT `sub` claim and referenced (without FK)
--     by product_db.product.owner_id in product-service.
-- DATA FLOW: AuthService.signup() INSERTs rows; login/UserService SELECT rows.
-- CRUD FLOW - PREVIOUS FILE: user/UserRepository.java (issues SQL against app_user)
-- CRUD FLOW - NEXT FILE:     PostgreSQL auth_db.app_user (terminal DB; rows return to UserRepository.java)
-- =============================================================================
CREATE TABLE app_user (
    -- UUID primary key (also written into JWT `sub` and product_db.product.owner_id).
    id            UUID         PRIMARY KEY,
    -- Lower-cased login identifier; unique index below enforces uniqueness.
    email         VARCHAR(255) NOT NULL,
    -- Display name shown in UI header and copied into JWT `name` claim.
    full_name     VARCHAR(100) NOT NULL,
    -- Encoded password hash from DelegatingPasswordEncoder (e.g. "{bcrypt}...").
    password_hash VARCHAR(255) NOT NULL,
    -- Role enum name ("USER" or "ADMIN").
    role          VARCHAR(20)  NOT NULL,
    -- UTC timestamp populated automatically by JPA auditing on INSERT.
    created_at    TIMESTAMPTZ  NOT NULL,
    -- UTC timestamp updated automatically by JPA auditing on INSERT/UPDATE.
    updated_at    TIMESTAMPTZ  NOT NULL
);

-- Emails are stored lower-cased by the application; the index enforces uniqueness.
CREATE UNIQUE INDEX uk_app_user_email ON app_user (email);
