package com.company.project.auth.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * FILE ROLE: Spring Data JPA repository for AppUser (auth_db.app_user).
 * WHY IT EXISTS: Generates parameterised SQL queries automatically without manual JDBC.
 *
 * CONNECTIONS & DATA FLOW:
 * - Used by auth/AuthService.java (existsByEmail, saveAndFlush, findByEmail),
 *   user/AppUserDetailsService.java (findByEmail), and user/UserService.java (findById).
 * - Direct boundary between Java service logic and PostgreSQL auth_db.
 *
 * CRUD DATA FLOW (DB boundary):
 * - PREVIOUS FILE: auth/AuthService.java, user/AppUserDetailsService.java, or user/UserService.java
 * - NEXT FILE:     PostgreSQL auth_db.app_user (V1__create_app_user.sql)
 * - RETURN FLOW:   AppUser / boolean -> back to calling service
 */
public interface UserRepository extends JpaRepository<AppUser, UUID> {

    /** Emails are stored lower-cased, so callers must normalise before querying. */
    // Generates: SELECT * FROM app_user WHERE email = ?
    Optional<AppUser> findByEmail(String email);

    // Generates: SELECT EXISTS (SELECT 1 FROM app_user WHERE email = ?)
    boolean existsByEmail(String email);
}
