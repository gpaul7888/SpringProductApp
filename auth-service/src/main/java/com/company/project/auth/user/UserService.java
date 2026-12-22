package com.company.project.auth.user;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FILE ROLE: Read-only service for user profile lookups.
 * WHY IT EXISTS: Keeps transaction scoping and entity-to-DTO mapping out of UserController.
 *
 * DATA FLOW: UserController.me() -> getById(UUID) -> UserRepository.findById()
 * -> auth_db.app_user -> maps to UserResponse (or throws UserNotFoundException).
 *
 * CRUD DATA FLOW (read-profile service):
 * - PREVIOUS FILE: user/UserController.java
 * - NEXT FILE:     user/UserRepository.java (findById -> auth_db.app_user)
 * - RETURN FLOW:   user/UserResponse.java -> user/UserController.java
 * - ERROR FLOW:    throws UserNotFoundException -> common/GlobalExceptionHandler.java
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse getById(UUID id) {
        // Query auth_db.app_user by primary key UUID.
        return userRepository.findById(id)
                // Map JPA entity to safe DTO (strips passwordHash).
                .map(UserResponse::from)
                // Raise domain 404 exception if the user record no longer exists.
                .orElseThrow(() -> new UserNotFoundException(id));
    }
}
