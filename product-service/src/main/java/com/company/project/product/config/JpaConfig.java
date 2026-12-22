package com.company.project.product.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Kept out of the application class so web-layer slice tests don't need JPA. */
/**
 * FILE ROLE: JPA auditing activation for product-service.
 * WHY IT EXISTS: Populates @CreatedDate/@LastModifiedDate on product/Product.java
 * automatically while staying separate so @WebMvcTest slices need no database.
 *
 * CONNECTIONS: Used when persisting product/Product.java to product_db.
 *
 * CRUD DATA FLOW (auditing hook):
 * - PREVIOUS FILE: product/ProductService.java (saveAndFlush)
 * - NEXT FILE:     product/Product.java (@CreatedDate / @LastModifiedDate) -> ProductRepository.java
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
public class JpaConfig {
}
