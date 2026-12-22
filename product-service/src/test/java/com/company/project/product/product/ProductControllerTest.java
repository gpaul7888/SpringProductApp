package com.company.project.product.product;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.project.product.config.SecurityConfig;
import com.company.project.product.product.dto.ProductResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Web-layer slice: real security filter chain, controller and error handling; services are mocked. */
/**
 * FILE ROLE: Web-layer slice tests (@WebMvcTest) for ProductController.
 * WHY IT EXISTS: Exercises the real SecurityConfig filter chain, validation,
 * ProblemDetail formatting, and 201 Location header without starting PostgreSQL or Eureka.
 *
 * CONNECTIONS: Imports config/SecurityConfig.java and mocks ProductService,
 * ProductSummaryService, and JwtDecoder (so no live auth-service is required).
 */
@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private ProductSummaryService summaryService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsRequestsWithoutAToken() throws Exception {
        // Unauthenticated GET must return 401 with RFC 9457 application/problem+json body.
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returnsFieldErrorsAsProblemDetail() throws Exception {
        // Send invalid name/price with a mock JWT and verify RFC 9457 `errors` map structure.
        mockMvc.perform(post("/api/products").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "price": -1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        // Stub service output (including optimistic-lock version) and verify HTTP 201 + Location.
        ProductResponse created = new ProductResponse(7L, "Pen", null, new BigDecimal("2.50"), USER_ID, "Ada",
                Instant.now(), Instant.now(), 0L, true);
        when(productService.create(any(), any())).thenReturn(created);

        mockMvc.perform(post("/api/products").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Pen", "price": 2.50}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/products/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.ownerName").value("Ada"));
    }

    @Test
    void updateReturns200WithIncrementedVersion() throws Exception {
        ProductResponse updated = new ProductResponse(7L, "Gel Pen", "Blue", new BigDecimal("3.00"), USER_ID, "Ada",
                Instant.now(), Instant.now(), 1L, true);
        when(productService.update(eq(7L), any(), any())).thenReturn(updated);

        mockMvc.perform(put("/api/products/7").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Gel Pen", "description": "Blue", "price": 3.00, "version": 0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Gel Pen"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void updateReturns403WhenCallerIsNotOwner() throws Exception {
        when(productService.update(eq(7L), any(), any())).thenThrow(new ProductAccessDeniedException(7L));

        mockMvc.perform(put("/api/products/7").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Gel Pen", "price": 3.00, "version": 0}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Not allowed"));
    }

    @Test
    void updateReturns409OnConcurrentVersionConflict() throws Exception {
        when(productService.update(eq(7L), any(), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 7L));

        mockMvc.perform(put("/api/products/7").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Gel Pen", "price": 3.00, "version": 0}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent update"));
    }

    @Test
    void deleteReturns204WhenAuthorized() throws Exception {
        doNothing().when(productService).delete(eq(7L), any());

        mockMvc.perform(delete("/api/products/7").with(user()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404WhenProductMissing() throws Exception {
        doThrow(new ProductNotFoundException(99L)).when(productService).delete(eq(99L), any());

        mockMvc.perform(delete("/api/products/99").with(user()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"));
    }

    @Test
    void getReturns404WhenProductMissing() throws Exception {
        when(productService.get(eq(99L), any())).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/99").with(user()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"));
    }

    @Test
    void listReturns400OnInvalidSortProperty() throws Exception {
        when(productService.search(any(), any(), any()))
                .thenThrow(new PropertyReferenceException("doesNotExist", TypeInformation.of(Product.class), List.of()));

        mockMvc.perform(get("/api/products").param("sort", "doesNotExist").with(user()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid sort property"));
    }

    // Helper attaching a synthetic Spring Security JWT matching auth-service's claims.
    private static RequestPostProcessor user() {
        return jwt().jwt(token -> token
                .subject(USER_ID.toString())
                .claim("name", "Ada")
                .claim("roles", List.of("USER")));
    }
}
