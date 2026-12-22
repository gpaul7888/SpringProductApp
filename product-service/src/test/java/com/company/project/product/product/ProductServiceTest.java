package com.company.project.product.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.project.product.product.dto.ProductRequest;
import com.company.project.product.product.dto.ProductResponse;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * FILE ROLE: Unit tests for ProductService CRUD and ownership rules.
 * WHY IT EXISTS: Verifies owner assignment, admin override, legacy NULL-owner
 * editing, 403/404 exceptions, and input trimming quickly without a database.
 *
 * CONNECTIONS: Tests product/ProductService.java with a mocked ProductRepository.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final CurrentUser ALICE = new CurrentUser(UUID.randomUUID(), "Alice", false, "Bearer a");
    private static final CurrentUser BOB = new CurrentUser(UUID.randomUUID(), "Bob", false, "Bearer b");
    private static final CurrentUser ADMIN = new CurrentUser(UUID.randomUUID(), "Admin", true, "Bearer c");

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createAssignsTheCallerAsOwner() {
        // Echo saved entity back and verify trimming + owner assignment from CurrentUser.
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(new ProductRequest("  Pen ", "  ", new BigDecimal("2.50")), ALICE);

        assertThat(response.name()).isEqualTo("Pen");
        assertThat(response.description()).isNull();
        assertThat(response.ownerId()).isEqualTo(ALICE.id());
        assertThat(response.ownerName()).isEqualTo("Alice");
        assertThat(response.editable()).isTrue();
    }

    @Test
    void anotherUserCannotDeleteSomeoneElsesProduct() {
        // Bob trying to delete Alice's product must raise 403 exception and skip delete().
        Product alicesPen = new Product("Pen", null, BigDecimal.ONE, ALICE.id(), "Alice");
        when(productRepository.findById(1L)).thenReturn(Optional.of(alicesPen));

        assertThatThrownBy(() -> productService.delete(1L, BOB)).isInstanceOf(ProductAccessDeniedException.class);
        verify(productRepository, never()).delete(any());
    }

    @Test
    void adminCanDeleteAnyProduct() {
        // ADMIN bypasses ownership check and proceeds to repository.delete().
        Product alicesPen = new Product("Pen", null, BigDecimal.ONE, ALICE.id(), "Alice");
        when(productRepository.findById(1L)).thenReturn(Optional.of(alicesPen));

        productService.delete(1L, ADMIN);

        verify(productRepository).delete(alicesPen);
    }

    @Test
    void legacyProductsWithoutOwnerAreEditableByAnyUser() {
        // Rows with ownerId == null remain editable by any authenticated user.
        Product legacy = new Product("Old", null, BigDecimal.TEN, null, null);
        when(productRepository.findById(2L)).thenReturn(Optional.of(legacy));
        when(productRepository.saveAndFlush(legacy)).thenReturn(legacy);

        ProductResponse response = productService.update(2L, new ProductRequest("Renamed", null, BigDecimal.TWO), BOB);

        assertThat(response.name()).isEqualTo("Renamed");
    }

    @Test
    void missingProductIsReportedAsNotFound() {
        // Unknown ID must raise ProductNotFoundException (mapped to HTTP 404).
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.get(99L, ALICE)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void updateRejectsStaleOptimisticLockVersion() {
        Product alicesPen = new Product("Pen", null, BigDecimal.ONE, ALICE.id(), "Alice");
        ReflectionTestUtils.setField(alicesPen, "version", 2L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(alicesPen));

        assertThatThrownBy(() -> productService.update(1L, new ProductRequest("Pen v2", null, BigDecimal.TEN, 1L), ALICE))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateSucceedsWhenOptimisticLockVersionMatches() {
        Product alicesPen = new Product("Pen", null, BigDecimal.ONE, ALICE.id(), "Alice");
        ReflectionTestUtils.setField(alicesPen, "version", 2L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(alicesPen));
        when(productRepository.saveAndFlush(alicesPen)).thenReturn(alicesPen);

        ProductResponse response = productService.update(1L, new ProductRequest("Pen v2", null, BigDecimal.TEN, 2L), ALICE);

        assertThat(response.name()).isEqualTo("Pen v2");
        assertThat(response.version()).isEqualTo(2L);
    }
}
