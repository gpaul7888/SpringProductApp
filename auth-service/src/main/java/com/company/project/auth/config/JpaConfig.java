package com.company.project.auth.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Fills {@code @CreatedDate} / {@code @LastModifiedDate} fields automatically. */
/**
 * FILE ROLE: JPA auditing activation for auth-service.
 * WHY IT EXISTS: Enables automatic population of @CreatedDate and @LastModifiedDate
 * on AppUser, kept in its own config class so slice tests need not load JPA.
 *
 * CONNECTIONS: Feeds timestamps into user/AppUser.java before persisting to auth_db.
 *
 * CRUD DATA FLOW (auditing hook):
 * - PREVIOUS FILE: auth/AuthService.java (saveAndFlush)
 * - NEXT FILE:     user/AppUser.java (@CreatedDate / @LastModifiedDate) -> user/UserRepository.java
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
public class JpaConfig {
}
