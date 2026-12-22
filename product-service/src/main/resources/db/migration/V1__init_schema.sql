-- =============================================================================
-- FILE ROLE: Initial Flyway migration creating product_db.product.
-- WHY IT EXISTS: Establishes the original baseline table before ownership and
-- auditing were added in V2__add_ownership_and_audit.sql.
-- CONNECTIONS: Never edit after running; evolve schema via new V*__*.sql files.
-- CRUD FLOW - PREVIOUS FILE: V2__add_ownership_and_audit.sql (builds on this table)
-- CRUD FLOW - NEXT FILE:     PostgreSQL product_db.product (terminal storage layer)
-- =============================================================================
CREATE TABLE product (
    -- Auto-incrementing primary key (widened from INT to BIGINT in V2).
    id SERIAL PRIMARY KEY,
    -- Required product title (up to 255 characters).
    name VARCHAR(255) NOT NULL,
    -- Exact decimal currency amount (8 integer digits, 2 decimal places).
    price DECIMAL(10,2) NOT NULL
);