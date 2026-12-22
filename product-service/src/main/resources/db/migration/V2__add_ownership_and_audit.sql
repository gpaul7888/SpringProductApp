-- =============================================================================
-- FILE ROLE: Flyway migration adding description, ownership, audit, and version.
-- WHY IT EXISTS: Upgrades V1's product table to match product/Product.java
-- (Hibernate runs ddl-auto=validate).
-- CONNECTIONS:
--   - owner_id stores auth-service's user UUID without a cross-DB foreign key.
--   - owner_name is denormalised at creation time (no HTTP call per list row).
--   - version backs @Version optimistic locking (note: not yet exposed in DTOs).
--   - Note: idx_product_name_lower is B-tree; leading-wildcard LIKE '%q%' queries
--     in ProductRepository won't use it without pg_trgm GIN indexing.
-- CRUD FLOW - PREVIOUS FILE: product/ProductRepository.java (issues SQL against these columns)
-- CRUD FLOW - NEXT FILE:     PostgreSQL product_db.product (terminal DB; rows return to ProductRepository.java)
-- =============================================================================
-- Ids become BIGINT (Java Long) so the table can grow beyond 2^31 rows.
ALTER TABLE product ALTER COLUMN id TYPE BIGINT;
ALTER SEQUENCE product_id_seq AS BIGINT;

-- Ownership is a plain user id from auth-service: no foreign key across service databases.
-- Existing rows keep NULL owners (they were created before login existed).
ALTER TABLE product
    -- Optional free-text description (candidate for future embeddings/search).
    ADD COLUMN description VARCHAR(1000),
    -- UUID copied from auth-service JWT `sub` (NULL for legacy pre-auth rows).
    ADD COLUMN owner_id    UUID,
    -- Denormalised owner display name copied from JWT `name` at creation.
    ADD COLUMN owner_name  VARCHAR(100),
    -- Audit timestamp set automatically on INSERT by JPA auditing.
    ADD COLUMN created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Audit timestamp updated automatically on INSERT/UPDATE by JPA auditing.
    ADD COLUMN updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Optimistic lock counter incremented by Hibernate on every UPDATE.
    ADD COLUMN version     BIGINT      NOT NULL DEFAULT 0;

-- Index speeding up owner count/sum queries in ProductSummaryService.
CREATE INDEX idx_product_owner_id ON product (owner_id);
-- Case-insensitive B-tree index on lower(name) (prefix search / sort helper).
CREATE INDEX idx_product_name_lower ON product (lower(name));
