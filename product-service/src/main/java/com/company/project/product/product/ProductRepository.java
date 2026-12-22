package com.company.project.product.product;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * FILE ROLE: Spring Data JPA repository for Product (product_db.product).
 * WHY IT EXISTS: Generates parameterised CRUD, paging, search, and aggregate SQL
 * without manual JDBC code.
 *
 * CONNECTIONS & DATA FLOW:
 * - Called by ProductService (search/list/get/saveAndFlush/delete) and
 *   ProductSummaryService (countByOwnerId, sumPriceByOwnerId, count).
 * - Direct boundary between Java service logic and PostgreSQL product_db.
 *
 * CRUD DATA FLOW (step 10 - DB boundary):
 * - PREVIOUS FILE: ProductService.java (CRUD) / ProductSummaryService.java (stats)
 * - NEXT FILE:     PostgreSQL product_db.product (V1__init_schema.sql + V2__add_ownership_and_audit.sql)
 * - RETURN FLOW:   Product / Page<Product> / aggregates -> ProductService.java / ProductSummaryService.java
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Generates case-insensitive substring search: WHERE lower(name) LIKE lower('%term%').
    Page<Product> findByNameContainingIgnoreCase(String name, Pageable pageable);

    // Counts how many products belong to a given owner UUID.
    long countByOwnerId(UUID ownerId);

    // Sums prices owned by the user; COALESCE ensures 0 instead of NULL when the user has none.
    @Query("select coalesce(sum(p.price), 0) from Product p where p.ownerId = :ownerId")
    BigDecimal sumPriceByOwnerId(@Param("ownerId") UUID ownerId);
}
