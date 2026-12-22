package com.company.project.product.product;

import com.company.project.product.product.dto.PageResponse;
import com.company.project.product.product.dto.ProductRequest;
import com.company.project.product.product.dto.ProductResponse;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * FILE ROLE: Core CRUD business logic, ownership checks, and transaction boundary.
 * WHY IT EXISTS: Centralises trimming, owner assignment from JWT, optimistic/audit
 * flushing, and owner/admin modification checks outside the controller.
 *
 * DATA FLOW:
 * - Inbound: called by ProductController with validated DTOs and CurrentUser.
 * - Persistence: reads/writes Product entities via ProductRepository -> product_db.product.
 * - Outbound: maps entities to dto/ProductResponse (with `editable` flag) or
 *   dto/PageResponse back to ProductController.
 *
 * CONNECTIONS:
 * - Throws ProductNotFoundException (404) and ProductAccessDeniedException (403),
 *   handled by common/GlobalExceptionHandler.java.
 * - Tested directly by src/test/.../ProductServiceTest.java.
 *
 * CRUD DATA FLOW (step 8):
 * - PREVIOUS FILE: ProductController.java (with dto/ProductRequest.java & CurrentUser.java)
 * - NEXT FILE:     Product.java (domain rules) -> ProductRepository.java (SQL to product_db)
 * - RETURN FLOW:   dto/ProductResponse.java / dto/PageResponse.java -> ProductController.java
 * - ERROR FLOW:    throws ProductNotFoundException / ProductAccessDeniedException
 *                  -> common/GlobalExceptionHandler.java
 */
@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Returns a stable paged list, filtered by name substring when ?q= is non-blank.
    public PageResponse<ProductResponse> search(String query, Pageable pageable, CurrentUser viewer) {
        Page<Product> page = StringUtils.hasText(query)
                // Case-insensitive search after trimming surrounding spaces.
                ? productRepository.findByNameContainingIgnoreCase(query.trim(), pageable)
                // Unfiltered paged catalog read.
                : productRepository.findAll(pageable);
        // Convert each entity to ProductResponse carrying `editable` for this viewer.
        return PageResponse.from(page.map(product -> ProductResponse.from(product, viewer)));
    }

    // Loads one product or throws 404, mapping it to ProductResponse with `editable`.
    public ProductResponse get(Long id, CurrentUser viewer) {
        return ProductResponse.from(findOrThrow(id), viewer);
    }

    // Write transaction overriding the class-level readOnly=true default.
    @Transactional
    public ProductResponse create(ProductRequest request, CurrentUser owner) {
        // Assign ownerId and ownerName strictly from the verified JWT (never from request body).
        Product product = new Product(request.name().trim(), trimToNull(request.description()), request.price(), owner.id(), owner.name());
        // Flush immediately so DB-generated id and audit timestamps exist before mapping response.
        product = productRepository.saveAndFlush(product);
        log.info("User {} created product {}", owner.id(), product.getId());
        return ProductResponse.from(product, owner);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request, CurrentUser user) {
        // Fetch entity and enforce owner/ADMIN check (throws 404 or 403 on failure).
        Product product = findModifiableOrThrow(id, user);
        // Reject stale form edits when the client supplied an outdated optimistic-lock version.
        if (request.version() != null && !Objects.equals(request.version(), product.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(Product.class, id);
        }
        // Mutate managed entity fields with normalised text values.
        product.update(request.name().trim(), trimToNull(request.description()), request.price());
        // Flush now so the audit timestamp and version are in the response.
        return ProductResponse.from(productRepository.saveAndFlush(product), user);
    }

    @Transactional
    public void delete(Long id, CurrentUser user) {
        // Reuses the same 404 + 403 guard before issuing DELETE.
        productRepository.delete(findModifiableOrThrow(id, user));
        log.info("User {} deleted product {}", user.id(), id);
    }

    // Shared lookup helper raising ProductNotFoundException (HTTP 404).
    private Product findOrThrow(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    // Shared authorisation guard raising ProductAccessDeniedException (HTTP 403).
    private Product findModifiableOrThrow(Long id, CurrentUser user) {
        Product product = findOrThrow(id);
        if (!product.canBeModifiedBy(user)) {
            throw new ProductAccessDeniedException(id);
        }
        return product;
    }

    // Normalises blank optional descriptions to SQL NULL.
    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
